package com.ucucraft.skills.warrior;

import com.ucucraft.skills.lang.LangManager;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * The warrior-only stance-pool menu: a chest of every stance the class offers, where clicking a
 * stance toggles it in or out of the player's cycle pool. The pool size grows with level
 * ({@code warrior.stance.pool-size}); neutral is always available and is not shown here. All the
 * rules — level gate, capacity, persistence — live in {@link StanceService}; this class only draws
 * them and turns a click into {@link StanceService#togglePool}.
 */
public final class StanceMenu implements Listener {

    /** Marks our inventory and remembers which stance sits in each slot. */
    private static final class Holder implements InventoryHolder {
        private final List<Stance> slots;
        private Inventory inventory;

        private Holder(List<Stance> slots) {
            this.slots = slots;
        }

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final Plugin plugin;
    private final LangManager lang;
    private final StanceService stances;

    public StanceMenu(Plugin plugin, LangManager lang, StanceService stances) {
        this.plugin = plugin;
        this.lang = lang;
        this.stances = stances;
    }

    /** Opens (or redraws) the pool menu for a warrior. */
    public void open(Player player) {
        List<Stance> shown = new ArrayList<>();
        String neutralId = stances.registry().neutral().id();
        for (Stance stance : stances.registry().all()) {
            if (!stance.id().equals(neutralId)) {
                shown.add(stance);
            }
        }
        shown.sort(Comparator.comparingInt(Stance::minLevel).thenComparing(Stance::id));

        int size = Math.min(54, Math.max(9, ((shown.size() + 8) / 9) * 9));
        Holder holder = new Holder(shown);
        Component title = lang.component("warrior.pool-title", Map.of(
                "used", String.valueOf(stances.pool(player).size()),
                "max", String.valueOf(stances.poolCapacity(stances.level(player)))));
        Inventory inventory = Bukkit.createInventory(holder, size, title);
        holder.inventory = inventory;

        int level = stances.level(player);
        for (int i = 0; i < shown.size() && i < size; i++) {
            inventory.setItem(i, icon(player, shown.get(i), level));
        }
        player.openInventory(inventory);
    }

    private ItemStack icon(Player player, Stance stance, int level) {
        boolean locked = stance.minLevel() > level;
        boolean inPool = stances.inPool(player, stance);
        ItemStack item = new ItemStack(stance.icon());
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }
        meta.displayName(plain(lang.parse(stances.displayName(stance), Map.of())));

        List<Component> lore = new ArrayList<>();
        if (stance.affinity() != null) {
            lore.add(plain(lang.component("warrior.pool-affinity",
                    Map.of("weapon", stance.affinity().weapon().name().toLowerCase()))));
        }
        if (locked) {
            lore.add(plain(lang.component("warrior.pool-locked",
                    Map.of("level", String.valueOf(stance.minLevel())))));
        } else if (inPool) {
            lore.add(plain(lang.component("warrior.pool-in")));
        } else {
            lore.add(plain(lang.component("warrior.pool-add")));
        }
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(inPool ? Boolean.TRUE : null);
        item.setItemMeta(meta);
        return item;
    }

    /** MiniMessage line with the vanilla item-lore italics turned off. */
    private Component plain(Component component) {
        return component.decoration(TextDecoration.ITALIC, false);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder holder)
                || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        event.setCancelled(true); // it is a picker, never a place to take items from
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= holder.slots.size() || event.getClickedInventory() != holder.inventory) {
            return;
        }
        if (stances.togglePool(player, holder.slots.get(slot))) {
            // Reopen next tick so the title's used/max count and the glints redraw.
            plugin.getServer().getScheduler().runTask(plugin, () -> open(player));
        }
    }
}
