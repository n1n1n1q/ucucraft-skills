package com.ucucraft.skills.runes;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.RunesmithClass;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.lang.LangManager;
import net.kyori.adventure.text.format.TextDecoration;
import net.ucucraft.items.api.ShimmerDissolveEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ArmorMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Shimmer takes enchanted gear apart and gives back some of the templates spent on it: one roll
 * per carve and upgrade, per trim-table level and per cosmetic trim. What comes back is a copy
 * that can't be duplicated, so shimmer never resets a duplication budget. A rune-curse eats them all.
 */
public final class ShimmerReclaim implements Listener {

    private final ConfigManager config;
    private final LangManager lang;
    private final ClassManager classes;
    private final RuneRegistry registry;
    private final RuneService runes;
    private final EnchantmentGate gate;
    private final RunesmithManager runesmiths;

    public ShimmerReclaim(ConfigManager config, LangManager lang, ClassManager classes, RuneRegistry registry,
                          RuneService runes, EnchantmentGate gate, RunesmithManager runesmiths) {
        this.config = config;
        this.lang = lang;
        this.classes = classes;
        this.registry = registry;
        this.runes = runes;
        this.gate = gate;
        this.runesmiths = runesmiths;
    }

    @EventHandler
    public void onDissolve(ShimmerDissolveEvent event) {
        ItemStack original = event.getOriginal();
        ItemStack remainder = event.getRemainder();
        if (remainder != null && remainder.hasItemMeta()) {
            Enchantment carved = registry.enchantmentOf(remainder, runes);
            if (runes.hasRune(remainder) && carved != null) runes.clearRune(remainder, carved);
            gate.clearTrims(remainder);
            event.setRemainder(remainder);
        }
        if (!config.raw().getBoolean("runes.shimmer.enabled", true) || original.getAmount() != 1) return;

        List<String> spent = spentTemplates(original);
        if (spent.isEmpty()) return;
        Player thrower = event.getThrower() == null ? null : Bukkit.getPlayer(event.getThrower());
        double chance = chance(thrower, event.getDurability());
        int returned = 0;
        for (String pattern : spent) {
            if (ThreadLocalRandom.current().nextDouble() >= chance) continue;
            ItemStack template = template(pattern);
            if (template == null) continue;
            runesmiths.markCopy(template);
            event.getDrops().add(template);
            returned++;
        }
        if (thrower != null) {
            Map<String, String> counts = Map.of("count", Integer.toString(returned), "total", Integer.toString(spent.size()));
            lang.send(thrower, returned > 0 ? "runes.shimmer-reclaimed" : "runes.shimmer-lost", counts);
        }
    }

    /** One pattern id per template the item consumed; nothing if a rune-curse sits on it. */
    private List<String> spentTemplates(ItemStack item) {
        List<String> spent = new ArrayList<>();
        if (runes.isCursed(item)) return spent;
        String carved = runes.patternId(item);
        if (carved != null) {
            for (int i = 0; i <= runes.upgrades(item); i++) spent.add(carved);
        }
        for (Enchantment enchantment : item.getEnchantments().keySet()) {
            String pattern = registry.tableTemplateFor(enchantment);
            if (pattern == null) continue;
            for (int i = gate.tableTemplatesSpent(item, enchantment); i > 0; i--) spent.add(pattern);
        }
        if (carved == null && item.getItemMeta() instanceof ArmorMeta armor && armor.hasTrim()) {
            var key = org.bukkit.Registry.TRIM_PATTERN.getKey(armor.getTrim().getPattern());
            if (key != null && key.getNamespace().equals("minecraft")) spent.add(key.getKey());
        }
        return spent;
    }

    /** Base chance plus the thrower's Runesmith bonus, the durability-weighted share scaled by wear. */
    private double chance(Player thrower, double durability) {
        var section = config.raw();
        double chance = section.getDouble("runes.shimmer.template-chance", 0.4);
        if (thrower != null && RunesmithClass.ID.equalsIgnoreCase(classes.profile(thrower).classId())) {
            chance += section.getDouble("runes.shimmer.runesmith-bonus-per-level", 0.05) * classes.profile(thrower).level();
        }
        double weight = Math.clamp(section.getDouble("runes.shimmer.durability-weight", 0.5), 0.0, 1.0);
        chance *= 1 - weight + weight * durability;
        return Math.clamp(chance, 0.0, section.getDouble("runes.shimmer.max-chance", 0.6));
    }

    private ItemStack template(String pattern) {
        if (!RuneRegistry.isPaperPattern(pattern)) {
            return new ItemStack(Material.valueOf(pattern.toUpperCase(Locale.ROOT) + "_ARMOR_TRIM_SMITHING_TEMPLATE"));
        }
        ItemStack paper = new ItemStack(Material.PAPER);
        String name = Character.toUpperCase(pattern.charAt(0)) + pattern.substring(1);
        paper.editMeta(meta -> {
            meta.displayName(lang.component("runes.shimmer-template-name", Map.of("pattern", name))
                    .decoration(TextDecoration.ITALIC, false));
            meta.setEnchantmentGlintOverride(true);
            meta.getPersistentDataContainer().set(RuneRegistry.tablePatternKey(), PersistentDataType.STRING, pattern);
        });
        return paper;
    }
}
