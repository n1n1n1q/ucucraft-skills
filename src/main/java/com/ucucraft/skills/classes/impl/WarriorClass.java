package com.ucucraft.skills.classes.impl;

import com.ucucraft.skills.classes.SkillClass;
import com.ucucraft.skills.config.ConfigManager;
import org.bukkit.entity.Player;

/** Warrior progression. Combat perks are applied per hit. */
public final class WarriorClass implements SkillClass {

    public static final String ID = "warrior";

    private final ConfigManager config;

    public WarriorClass(ConfigManager config) {
        this.config = config;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String displayNameKey() {
        return "class-names." + ID;
    }

    @Override
    public int xpForLevel(int level) {
        return (int) Math.round(config.baseXp() * Math.pow(config.multiplier(), level - 1));
    }

    @Override
    public void applyBonuses(Player player, int level) {
        // Combat reads the current profile when a hit lands.
    }

    @Override
    public void clearBonuses(Player player) {
        // Nothing to revert.
    }
}
