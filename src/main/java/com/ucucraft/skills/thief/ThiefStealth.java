package com.ucucraft.skills.thief;

import com.ucucraft.countries.api.IntrusionStealth;
import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.ThiefClass;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.data.PlayerProfile;
import org.bukkit.entity.Player;

/**
 * Thieves slip onto foreign country land quietly: Countries delays the intrusion alert by a few
 * seconds per Thief level, and from {@code thief.stealth.silent-level} only alerts once the
 * Thief breaks, places or opens something. Registered with the ServicesManager only when the
 * Countries plugin is present.
 */
public final class ThiefStealth implements IntrusionStealth {

    private final ConfigManager config;
    private final ClassManager classes;

    public ThiefStealth(ConfigManager config, ClassManager classes) {
        this.config = config;
        this.classes = classes;
    }

    @Override
    public Stealth stealth(Player intruder) {
        var raw = config.raw();
        if (!raw.getBoolean("thief.enabled", true) || !raw.getBoolean("thief.stealth.enabled", true)) {
            return Stealth.NONE;
        }
        PlayerProfile profile = classes.profile(intruder);
        if (!profile.hasClass() || !ThiefClass.ID.equalsIgnoreCase(profile.classId())) {
            return Stealth.NONE;
        }
        int level = profile.level();
        if (level < raw.getInt("thief.stealth.min-level", 1)) {
            return Stealth.NONE;
        }
        int delay = Math.min(raw.getInt("thief.stealth.max-delay-seconds", 60),
                level * raw.getInt("thief.stealth.delay-seconds-per-level", 3));
        int silentLevel = raw.getInt("thief.stealth.silent-level", 5);
        return new Stealth(Math.max(0, delay), silentLevel > 0 && level >= silentLevel);
    }

    /** Registers with Countries; touches its classes only here, so a missing Countries is harmless. */
    public static boolean register(org.bukkit.plugin.Plugin plugin, ConfigManager config, ClassManager classes) {
        if (!plugin.getServer().getPluginManager().isPluginEnabled("Countries")) {
            return false;
        }
        try {
            plugin.getServer().getServicesManager().register(IntrusionStealth.class,
                    new ThiefStealth(config, classes), plugin, org.bukkit.plugin.ServicePriority.Normal);
            return true;
        } catch (NoClassDefFoundError oldCountries) {
            plugin.getLogger().warning("Thief stealth needs a Countries build with raid alerts.");
            return false;
        }
    }
}
