package com.ucucraft.skills.smithing;

import com.ucucraft.skills.SkillsPlugin;
import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.BlacksmithClass;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.lang.LangManager;
import net.ucucraft.items.api.BlacksmithAccess;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.ServicePriority;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** Craft permission and anvil reforging share the same live class check. */
public final class SmithingManager implements Listener, BlacksmithAccess {
    private static final NamespacedKey ITEM_ID = new NamespacedKey("ucucraftitems", "item_id");
    private final ClassManager classes;
    private final ConfigManager config;
    private final LangManager lang;
    private final ModifierService modifiers;
    private final ModifierRegistry registry;
    private final ModifierRoller roller;

    public SmithingManager(ClassManager classes, ConfigManager config, LangManager lang,
                           ModifierService modifiers, ModifierRegistry registry, ModifierRoller roller) {
        this.classes = classes;
        this.config = config;
        this.lang = lang;
        this.modifiers = modifiers;
        this.registry = registry;
        this.roller = roller;
    }

    public void register(SkillsPlugin plugin) {
        plugin.getServer().getServicesManager().register(BlacksmithAccess.class, this, plugin, ServicePriority.Normal);
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
    }

    @Override
    public boolean canForge(Player player) {
        return config.raw().getBoolean("smithing.enabled", true)
                && BlacksmithClass.ID.equals(classes.profile(player).classId());
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHammer(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.getClickedBlock() == null || !Tag.ANVIL.isTagged(event.getClickedBlock().getType())
                || !player.isSneaking()) {
            return;
        }
        var inv = player.getInventory();
        var hammerId = inv.getItemInOffHand().getPersistentDataContainer().get(ITEM_ID, PersistentDataType.STRING);
        if (!"blacksmith_hammer".equals(hammerId)) {
            return;
        }
        event.setCancelled(true);
        if (!canForge(player)) {
            lang.send(player, "smithing.hammer-class");
            return;
        }
        var gear = inv.getItemInMainHand();
        GearType type = GearType.of(gear.getType());
        if (gear.getAmount() != 1 || type == null || type == GearType.BOW) {
            lang.send(player, "smithing.hammer-gear");
            return;
        }
        if (modifiers.isDebuff(gear)) {
            modifiers.clearModifier(gear);
            inv.setItemInMainHand(gear);
            lang.send(player, "smithing.fix-done");
            return;
        }
        int max = config.raw().getInt("smithing.reroll.max-rerolls", 5);
        if (modifiers.rerollCount(gear) >= max) {
            lang.send(player, "smithing.reroll-limit", Map.of("max", String.valueOf(max)));
            return;
        }
        var pool = registry.positivesFor(type);
        if (pool.isEmpty()) {
            lang.send(player, "smithing.no-modifier");
            return;
        }
        var roll = roller.rollPositive("smithing", classes.profile(player).level(), type)
                .orElseGet(() -> new ModifierRoller.Roll(pool.get(ThreadLocalRandom.current().nextInt(pool.size())), 1));
        modifiers.apply(gear, roll.modifier(), roll.tier());
        modifiers.incrementReroll(gear);
        inv.setItemInMainHand(gear);
        lang.send(player, "smithing.reroll-done", Map.of("name", roll.modifier().tier(roll.tier()).name()));
    }
}
