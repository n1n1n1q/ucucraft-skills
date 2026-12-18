package com.ucucraft.skills.runes;

import com.ucucraft.skills.util.ActionBars;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.inventory.InventoryOpenEvent;
import com.ucucraft.skills.config.ConfigManager;
import com.ucucraft.skills.lang.LangManager;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Map;

/** A preview of two player inventory slots. Originals stay in player storage through disconnects and reloads. */
public final class TrimTable implements Listener {
    private static final int LEFT = 10;
    private static final int RESULT = 13;
    private static final int RIGHT = 16;
    private final RuneRegistry registry;
    private final EnchantmentGate gate;
    private final LangManager lang;
    private final ConfigManager config;

    public TrimTable(RuneRegistry registry, EnchantmentGate gate, LangManager lang, ConfigManager config) {
        this.registry = registry;
        this.gate = gate;
        this.lang = lang;
        this.config = config;
    }

    private final class Session implements InventoryHolder {
        final Location table;
        final Inventory view;
        int gearSlot = -1;
        int trimSlot = -1;
        ItemStack quotedGear;
        ItemStack quotedTrim;
        Enchantment quotedEnchant;
        int quotedCost;
        int quotedLevel;

        Session(Location table) {
            this.table = table;
            view = Bukkit.createInventory(this, 27, lang.component("trim-table.title"));
        }

        @Override
        public Inventory getInventory() { return view; }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void open(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND
                || event.useInteractedBlock() == Event.Result.DENY || event.getClickedBlock() == null
                || event.getClickedBlock().getType() != Material.ENCHANTING_TABLE
                || !gate.enchanter(event.getPlayer()) || !event.getPlayer().isSneaking() || !event.getPlayer().getInventory().getItemInMainHand().getType().isAir()) return;
        event.setCancelled(true);
        Session session = new Session(event.getClickedBlock().getLocation());
        render(session, event.getPlayer());
        event.getPlayer().openInventory(session.view);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void hint(InventoryOpenEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;
        InventoryType type = event.getInventory().getType();
        if (type == InventoryType.ENCHANTING && gate.enchanter(player)) {
            ActionBars.send(player, lang.component("trim-table.hint"));
        } else if (type == InventoryType.ANVIL && !gate.enchanter(player)) {
            ActionBars.send(player, lang.component("trim-table.anvil-hint"));
        }
    }

    @EventHandler
    public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Session) event.setCancelled(true);
    }

    @EventHandler
    public void click(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Session s)) return;
        boolean denied = event.isCancelled();
        event.setCancelled(true);
        if (denied || !(event.getWhoClicked() instanceof Player player)
                || (event.getClick() != ClickType.LEFT && event.getClick() != ClickType.RIGHT)) return;
        if (!gate.enchanter(player) || !player.getWorld().equals(s.table.getWorld()) || player.getLocation().distanceSquared(s.table) > 64
                || s.table.getBlock().getType() != Material.ENCHANTING_TABLE) {
            player.closeInventory();
            return;
        }
        if (event.getRawSlot() >= s.view.getSize() && event.getClickedInventory() != null) {
            ItemStack selected = event.getCurrentItem();
            if (selected == null || selected.getType().isAir()) return;
            if (registry.tableEnchantment(selected) != null || RuneRegistry.templatePatternId(selected) != null) s.trimSlot = event.getSlot();
            else s.gearSlot = event.getSlot();
        } else if (event.getRawSlot() == LEFT) s.gearSlot = -1;
        else if (event.getRawSlot() == RIGHT) s.trimSlot = -1;
        else if (event.getRawSlot() == RESULT) apply(s, player);
        render(s, player);
    }

    private ItemStack selected(Player player, int slot) {
        return slot < 0 ? null : player.getInventory().getItem(slot);
    }

    private void render(Session s, Player player) {
        ItemStack gear = selected(player, s.gearSlot);
        ItemStack trim = selected(player, s.trimSlot);
        s.view.setItem(LEFT, gear == null ? button(Material.IRON_SWORD, "trim-table.gear") : gear.clone());
        s.view.setItem(RIGHT, trim == null ? button(Material.PAPER, "trim-table.trim") : trim.clone());
        s.quotedGear = null;
        ItemStack preview = button(Material.BOOK, "trim-table.choose");
        if (gear != null && trim != null) {
            var enchant = registry.tableEnchantment(trim);
            int level = nextLevel(gear, enchant);
            if (level > 0) {
                s.quotedEnchant = enchant;
                s.quotedGear = gear.clone();
                s.quotedTrim = trim.clone();
                s.quotedLevel = level;
                s.quotedCost = cost(level);
                preview = gear.clone();
                preview.addUnsafeEnchantment(enchant, level);
                var price = lang.component("trim-table.confirm", Map.of("cost", Integer.toString(s.quotedCost)));
                preview.editMeta(meta -> meta.lore(List.of(price)));
            } else preview = button(Material.BARRIER, "trim-table.unavailable");
        }
        s.view.setItem(RESULT, preview);
    }

    private ItemStack button(Material material, String key) {
        ItemStack icon = new ItemStack(material);
        icon.editMeta(meta -> meta.displayName(lang.component(key)));
        return icon;
    }

    private int nextLevel(ItemStack gear, Enchantment enchant) {
        if (enchant == null || gear.getAmount() != 1 || gear.getMaxStackSize() != 1) return 0;
        if (!enchant.canEnchantItem(gear) || gate.isBanned(enchant)) return 0;
        for (var existing : gear.getEnchantments().keySet()) {
            if (!existing.equals(enchant) && enchant.conflictsWith(existing)) return 0;
        }
        int level = gear.getEnchantmentLevel(enchant) + 1;
        return level <= gate.trimCap(enchant) ? level : 0;
    }

    private int cost(int level) {
        return Math.max(1, config.raw().getInt("enchanting.trim-level-cost", 2)) * level;
    }

    private void apply(Session s, Player player) {
        if (!gate.enchanter(player)) return;
        ItemStack gear = selected(player, s.gearSlot);
        ItemStack trim = selected(player, s.trimSlot);
        if (s.quotedGear == null || !s.quotedGear.equals(gear) || !s.quotedTrim.equals(trim)) return;
        var enchant = registry.tableEnchantment(trim);
        int level = nextLevel(gear, enchant);
        if (level == 0 || !enchant.equals(s.quotedEnchant) || level != s.quotedLevel || cost(level) != s.quotedCost) return;
        if (player.getLevel() < s.quotedCost) {
            lang.send(player, "trim-table.low-xp");
            return;
        }
        var result = gear.clone();
        result.addUnsafeEnchantment(enchant, level);
        gate.recordTrim(result, enchant, level);
        var bag = player.getInventory();
        bag.setItem(s.gearSlot, result);
        bag.setItem(s.trimSlot, trim.getAmount() == 1 ? null : trim.asQuantity(trim.getAmount() - 1));
        player.giveExpLevels(-s.quotedCost);
        lang.send(player, "trim-table.applied");
    }

    public void closeViews() {
        for (var player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Session) player.closeInventory();
        }
    }
}
