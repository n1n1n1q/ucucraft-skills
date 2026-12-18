package com.ucucraft.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

/** Every vanilla enchantment except the curses has exactly one template (docs/enchantment-sources.md). */
class EnchantmentCoverageTest {
    private static final String[] PATTERNS = {"bolt", "coast", "dune", "eye", "flow", "host", "raiser", "rib",
        "sentry", "shaper", "silence", "snout", "spire", "tide", "vex", "ward", "wayfinder", "wild"};
    private static final Set<String> ALL = Set.of("protection", "fire_protection", "blast_protection",
        "projectile_protection", "feather_falling", "thorns", "unbreaking", "respiration", "aqua_affinity",
        "depth_strider", "frost_walker", "soul_speed", "swift_sneak", "mending", "sharpness", "smite",
        "bane_of_arthropods", "knockback", "fire_aspect", "looting", "sweeping_edge", "lunge", "density", "breach",
        "wind_burst", "efficiency", "fortune", "silk_touch", "power", "punch", "flame", "infinity", "multishot",
        "piercing", "quick_charge", "impaling", "riptide", "loyalty", "channeling", "lure", "luck_of_the_sea");
    /** Vanilla maximum IV or V, or reserved for carving: these must be carveable vanilla patterns. */
    private static final Set<String> CARVED = Set.of("protection", "fire_protection", "blast_protection",
        "projectile_protection", "feather_falling", "sharpness", "smite", "bane_of_arthropods", "density", "breach",
        "efficiency", "power", "piercing", "impaling", "mending", "silk_touch", "infinity");
    /** Old paper names that stay mapped so earlier drops keep working. */
    private static final Set<String> ALIASES = Set.of("fortune");

    private static YamlConfiguration load(String path) throws IOException {
        var in = EnchantmentCoverageTest.class.getResourceAsStream("/" + path);
        assertTrue(in != null, "missing " + path);
        try (var reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }

    @Test
    void everyEnchantmentHasOneTemplate() throws IOException {
        Map<String, String> owner = new HashMap<>();
        for (String pattern : PATTERNS) {
            String enchant = load("runes/" + pattern + ".yml").getString("enchantment");
            assertTrue(owner.putIfAbsent(enchant, pattern) == null, enchant + " has two templates");
        }
        var table = load("config.yml").getConfigurationSection("enchanting.table-patterns");
        for (String pattern : table.getKeys(false)) {
            if (ALIASES.contains(pattern)) continue;
            String enchant = table.getString(pattern).replace("minecraft:", "");
            assertTrue(!CARVED.contains(enchant), enchant + " needs a vanilla pattern to be carved, not " + pattern);
            assertTrue(owner.putIfAbsent(enchant, pattern) == null, enchant + " has two templates");
        }
        assertEquals(new TreeSet<>(ALL), new TreeSet<>(owner.keySet()));
    }
}
