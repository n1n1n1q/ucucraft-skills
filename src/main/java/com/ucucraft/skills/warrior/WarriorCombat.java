package com.ucucraft.skills.warrior;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.WarriorClass;
import com.ucucraft.skills.config.ConfigManager;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Tag;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Charged strikes and shield training against hostile mobs. */
public final class WarriorCombat implements Listener {
    private record Swing(UUID target, int tick) {}

    private final Plugin plugin;
    private final ConfigManager config;
    private final ClassManager classes;
    private final Map<UUID, Swing> swings = new HashMap<>();

    public WarriorCombat(Plugin plugin, ConfigManager config, ClassManager classes) {
        this.plugin = plugin;
        this.config = config;
        this.classes = classes;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void beforeSwing(PrePlayerAttackEntityEvent event) {
        Player player = event.getPlayer();
        swings.remove(player.getUniqueId());
        if (!event.willAttack() || !(event.getAttacked() instanceof Enemy)
                || player.getAttackCooldown() < 1.0f || level(player) < 1) {
            return;
        }
        Material weapon = player.getInventory().getItemInMainHand().getType();
        if (Tag.ITEMS_SWORDS.isTagged(weapon) || Tag.ITEMS_AXES.isTagged(weapon)) {
            swings.put(player.getUniqueId(), new Swing(event.getAttacked().getUniqueId(), Bukkit.getCurrentTick()));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (event.getCause() != DamageCause.ENTITY_ATTACK) {
            return;
        }
        if (event.getDamager() instanceof Player player && event.getEntity() instanceof Enemy) {
            Swing swing = swings.remove(player.getUniqueId());
            if (swing != null && swing.tick() == Bukkit.getCurrentTick()
                    && swing.target().equals(event.getEntity().getUniqueId()) && !classes.profile(player).inGuardStance()) {
                double bonus = config.raw().getDouble("warrior.strike.bonus-per-level", 0.025) * level(player);
                event.setDamage(event.getDamage() * (1 + Math.min(bonus, config.raw().getDouble("warrior.strike.max-bonus", 0.10))));
            }
        } else if (event.getDamager() instanceof Enemy && event.getEntity() instanceof Player player
                && config.raw().getBoolean("warrior.enabled", true) && classes.profile(player).inGuardStance()
                && player.getInventory().getItemInOffHand().getType() == Material.SHIELD) {
            double reduction = config.raw().getDouble("warrior.shield.damage-reduction", 0.05);
            event.setDamage(event.getDamage() * (1 - Math.clamp(reduction, 0, 1)));
        }
    }

    private int level(Player player) {
        var profile = classes.profile(player);
        return config.raw().getBoolean("warrior.enabled", true) && WarriorClass.ID.equals(profile.classId())
                ? profile.level() : 0;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        swings.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        clearLegacyStance(event.getPlayer());
    }

    /** Old stance and war-cry attributes could persist on a logged-out player. */
    public void clearLegacyStance(Player player) {
        player.getPersistentDataContainer().remove(new NamespacedKey(plugin, "warrior_stance"));
        player.getPersistentDataContainer().remove(new NamespacedKey(plugin, "warrior_pool"));
        for (var attribute : Registry.ATTRIBUTE) {
            var instance = player.getAttribute(attribute);
            if (instance == null) {
                continue;
            }
            for (var modifier : instance.getModifiers()) {
                NamespacedKey key = modifier.getKey();
                if (key.getNamespace().equals(plugin.namespace()) && (key.getKey().startsWith("stance_")
                        || key.getKey().startsWith("cry_") || key.getKey().startsWith("shred_"))) {
                    instance.removeModifier(modifier);
                }
            }
        }
    }
}
