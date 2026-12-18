package com.ucucraft.skills.command;

import com.ucucraft.skills.lang.LangManager;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import com.ucucraft.skills.util.ActionBars;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The admin-only {@code /damage} toggle: while it is on for a player, every hit they land flashes the
 * final damage dealt on their action bar. Read-only — it runs at {@code MONITOR} and never touches
 * the event, so it reports exactly what the target loses after every other plugin and vanilla armour.
 */
public final class DamageMeter implements Listener {

    private final Plugin plugin;
    private final LangManager lang;
    private final Set<UUID> showing = new HashSet<>();

    public DamageMeter(Plugin plugin, LangManager lang) {
        this.plugin = plugin;
        this.lang = lang;
    }

    /** /skills damage [on|off]: toggles the readout, or sets it when a state is given. */
    void toggle(CommandSender sender, String state) {
        if (!sender.hasPermission(SkillsCommand.ADMIN)) {
            lang.send(sender, "general.no-permission");
            return;
        }
        if (!(sender instanceof Player player)) {
            lang.send(sender, "general.players-only");
            return;
        }
        UUID uuid = player.getUniqueId();
        boolean wanted = state != null
                ? state.equalsIgnoreCase("on")
                : !showing.contains(uuid);
        if (wanted) {
            showing.add(uuid);
        } else {
            showing.remove(uuid);
        }
        lang.send(player, wanted ? "damage.enabled" : "damage.disabled");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        Player attacker = attackerOf(event);
        if (attacker == null || !showing.contains(attacker.getUniqueId())) {
            return;
        }
        ActionBars.send(plugin, attacker, lang.component("damage.hit", Map.of(
                "target", targetName(event.getEntity()),
                "damage", String.format(Locale.ROOT, "%.1f", event.getFinalDamage()))));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        showing.remove(event.getPlayer().getUniqueId());
    }

    private Player attackerOf(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player direct) {
            return direct;
        }
        if (event.getDamager() instanceof Projectile projectile
                && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }
        return null;
    }

    private String targetName(Entity entity) {
        return entity instanceof Player player ? player.getName() : entity.getName();
    }

}
