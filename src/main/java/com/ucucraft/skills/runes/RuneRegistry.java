package com.ucucraft.skills.runes;

import org.bukkit.inventory.ItemStack;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.meta.trim.TrimPattern;
import org.bukkit.plugin.Plugin;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Loads rune definitions from {@code runes/}. Each {@code .yml} file is one rune; the file name
 * (minus extension) is both its id and the vanilla trim pattern it maps to. A pattern with no file
 * here is simply not a rune.
 */
public final class RuneRegistry {

    /** Bundled seed files, copied to the data folder on first run — one per vanilla trim pattern. */
    private static final String[] DEFAULTS = {
            "runes/coast.yml", "runes/dune.yml", "runes/eye.yml", "runes/host.yml",
            "runes/raiser.yml", "runes/rib.yml", "runes/sentry.yml", "runes/shaper.yml",
            "runes/silence.yml", "runes/snout.yml", "runes/spire.yml", "runes/tide.yml",
            "runes/vex.yml", "runes/ward.yml", "runes/wayfinder.yml", "runes/wild.yml",
            "runes/bolt.yml", "runes/flow.yml",
    };

    private static final NamespacedKey TABLE_PATTERN = new NamespacedKey("ucucraftskills", "trim_pattern");
    private final Map<String, Enchantment> tablePatterns = new LinkedHashMap<>();
    private final Plugin plugin;
    private final Map<String, Rune> byId = new LinkedHashMap<>();
    private final Map<Enchantment, Rune> byEnchantment = new LinkedHashMap<>();

    public RuneRegistry(Plugin plugin) {
        this.plugin = plugin;
    }

    public void load() {
        tablePatterns.clear();
        var section = plugin.getConfig().getConfigurationSection("enchanting.table-patterns");
        if (section != null) {
            for (String id : section.getKeys(false)) {
                var enchantKey = NamespacedKey.fromString(section.getString(id, ""));
                var enchant = enchantKey == null ? null : Registry.ENCHANTMENT.get(enchantKey);
                if (enchant == null) plugin.getLogger().warning("Unknown table enchantment for " + id);
                else tablePatterns.put(id, enchant);
            }
        }
        byId.clear();
        byEnchantment.clear();
        seedDefaults();
        File dir = new File(plugin.getDataFolder(), "runes");
        File[] files = dir.listFiles((d, n) -> n.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                String id = file.getName().substring(0, file.getName().length() - 4).toLowerCase(Locale.ROOT);
                Rune rune = parse(id, YamlConfiguration.loadConfiguration(file));
                if (rune != null) {
                    byId.put(id, rune);
                    byEnchantment.put(rune.enchantment(), rune);
                }
            }
        }
        plugin.getLogger().info("Loaded " + byId.size() + " runes.");
    }

    private void seedDefaults() {
        for (String path : DEFAULTS) {
            if (plugin.getResource(path) != null && !new File(plugin.getDataFolder(), path).exists()) {
                plugin.saveResource(path, false);
            }
        }
    }

    private Rune parse(String id, YamlConfiguration yaml) {
        TrimPattern pattern = Registry.TRIM_PATTERN.get(NamespacedKey.minecraft(id));
        if (pattern == null) {
            plugin.getLogger().warning("Rune '" + id + "' does not name a vanilla trim pattern, skipping.");
            return null;
        }
        String enchantId = yaml.getString("enchantment");
        Enchantment enchantment = enchantId == null ? null
                : Registry.ENCHANTMENT.get(NamespacedKey.minecraft(enchantId.toLowerCase(Locale.ROOT)));
        if (enchantment == null) {
            plugin.getLogger().warning("Rune '" + id + "' references unknown enchantment '" + enchantId + "', skipping.");
            return null;
        }
        int minLevel = Math.max(1, yaml.getInt("min-class-level", 1));
        return new Rune(id, pattern, enchantment, minLevel);
    }

    private static final String TEMPLATE_SUFFIX = "_ARMOR_TRIM_SMITHING_TEMPLATE";

    static String templatePatternId(ItemStack item) {
        if (item == null) {
            return null;
        }
        String name = item.getType().name();
        return name.endsWith(TEMPLATE_SUFFIX)
                ? name.substring(0, name.length() - TEMPLATE_SUFFIX.length()).toLowerCase(Locale.ROOT)
                : null;
    }

    Enchantment tableEnchantment(ItemStack item) {
        if (item != null && item.getType() == org.bukkit.Material.PAPER) {
            String id = item.getPersistentDataContainer().get(TABLE_PATTERN, org.bukkit.persistence.PersistentDataType.STRING);
            return tablePatterns.get(id);
        }
        Rune rune = get(templatePatternId(item));
        return rune == null ? null : rune.enchantment();
    }

    /** The template the trim table takes for this enchantment: its paper pattern, else its vanilla pattern. */
    String tableTemplateFor(Enchantment enchantment) {
        for (var entry : tablePatterns.entrySet()) {
            if (entry.getValue().equals(enchantment)) return entry.getKey();
        }
        Rune rune = byEnchantment(enchantment);
        return rune == null ? null : rune.id();
    }

    static boolean isPaperPattern(String id) {
        return org.bukkit.Material.matchMaterial(id.toUpperCase(Locale.ROOT) + TEMPLATE_SUFFIX) == null;
    }

    static NamespacedKey tablePatternKey() {
        return TABLE_PATTERN;
    }

    public Rune get(String id) {
        return id == null ? null : byId.get(id.toLowerCase(Locale.ROOT));
    }

    /** The rune (if any) whose pattern grants this exact vanilla enchantment. */
    public Rune byEnchantment(Enchantment enchantment) {
        return enchantment == null ? null : byEnchantment.get(enchantment);
    }

    /**
     * The enchantment a runed item actually carries: the one recorded at carving, else the
     * {@code runes.legacy-enchantments} entry for its pattern, else the pattern's current rune.
     */
    public Enchantment enchantmentOf(ItemStack item, RuneService runes) {
        Enchantment recorded = runes.recordedEnchantment(item);
        if (recorded != null) return recorded;
        String pattern = runes.patternId(item);
        if (pattern == null) return null;
        String legacy = plugin.getConfig().getString("runes.legacy-enchantments." + pattern.toLowerCase(Locale.ROOT));
        NamespacedKey key = legacy == null ? null : NamespacedKey.fromString(legacy.toLowerCase(Locale.ROOT));
        Enchantment old = key == null ? null : Registry.ENCHANTMENT.get(key);
        if (old != null) return old;
        Rune rune = get(pattern);
        return rune == null ? null : rune.enchantment();
    }

    public List<Rune> all() {
        return List.copyOf(byId.values());
    }
}
