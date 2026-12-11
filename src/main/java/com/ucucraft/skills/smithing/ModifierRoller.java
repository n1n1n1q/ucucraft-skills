package com.ucucraft.skills.smithing;

import com.ucucraft.skills.config.ConfigManager;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Decides which modifier (if any) a craft/reroll produces. Positive rolls use the configured
 * level table for the crafter.
 */
public final class ModifierRoller {

    /** A rolled modifier at a specific tier. */
    public record Roll(Modifier modifier, int tier) {
    }

    private final ConfigManager config;
    private final ModifierRegistry registry;

    public ModifierRoller(ConfigManager config, ModifierRegistry registry) {
        this.config = config;
        this.registry = registry;
    }

    /** Roll using the class's level table. Empty results can fall back to tier one at a forge. */
    public Optional<Roll> rollPositive(String base, int level, GearType type) {
        List<Modifier> pool = registry.positivesFor(type);
        if (pool.isEmpty()) {
            return Optional.empty();
        }
        ConfigurationSection cfg = config.raw().getConfigurationSection(
                base + ".levels." + Math.max(1, Math.min(4, level)));
        if (cfg == null) {
            return Optional.empty();
        }
        double chance = Math.clamp(cfg.getDouble("base-chance", 0.2), 0, 1);
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        if (rnd.nextDouble() > chance) {
            return Optional.empty();
        }

        int maxTier = cfg.getInt("max-tier", 2);
        int tier = weightedTier(cfg.getIntegerList("tier-weights"), maxTier);
        Modifier modifier = pool.get(rnd.nextInt(pool.size()));
        tier = Math.min(tier, modifier.maxTier());
        return tier < 1 ? Optional.empty() : Optional.of(new Roll(modifier, tier));
    }

    private static int weightedTier(List<Integer> weights, int maxTier) {
        int total = 0;
        for (int i = 0; i < maxTier && i < weights.size(); i++) {
            total += Math.max(0, weights.get(i));
        }
        if (total <= 0) {
            return 1;
        }
        int pick = ThreadLocalRandom.current().nextInt(total);
        for (int i = 0; i < maxTier && i < weights.size(); i++) {
            pick -= Math.max(0, weights.get(i));
            if (pick < 0) {
                return i + 1;
            }
        }
        return 1;
    }
}
