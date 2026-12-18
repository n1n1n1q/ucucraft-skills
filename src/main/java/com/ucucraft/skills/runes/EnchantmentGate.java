package com.ucucraft.skills.runes;

import com.ucucraft.skills.classes.ClassManager;
import com.ucucraft.skills.classes.impl.RunesmithClass;
import com.ucucraft.skills.config.ConfigManager;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.enchantments.EnchantmentOffer;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.VillagerAcquireTradeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.LootGenerateEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.GrindstoneInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantInventory;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Enforces the ordinary level-I ceiling for each enchantment. A carved rune or table trim
 * can preserve its recorded level when its owner repairs or trades the item.
 */
public final class EnchantmentGate implements Listener {

    private final ConfigManager config;
    private final RuneRegistry registry;
    private final RuneService runes;
    private final ClassManager classes;

    public EnchantmentGate(ConfigManager config, RuneRegistry registry, RuneService runes, ClassManager classes) {
        this.classes = classes;
        this.config = config;
        this.registry = registry;
        this.runes = runes;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPrepareEnchant(PrepareItemEnchantEvent event) {
        if (!enabled()) return;
        EnchantmentOffer[] offers = event.getOffers();
        for (int i = 0; i < offers.length; i++) {
            EnchantmentOffer offer = offers[i];
            if (offer == null) continue;
            int max = cap(offer.getEnchantment());
            if (max == 0) {
                offers[i] = null;
            } else if (offer.getEnchantmentLevel() > max) {
                offer.setEnchantmentLevel(max);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEnchantItem(EnchantItemEvent event) {
        if (!enabled()) return;
        Map<Enchantment, Integer> toAdd = event.getEnchantsToAdd();
        toAdd.entrySet().removeIf(entry -> cap(entry.getKey()) == 0);
        toAdd.replaceAll((enchant, level) -> Math.min(level, cap(enchant)));
        if (toAdd.isEmpty()) event.setCancelled(true);
    }

    boolean enchanter(Player player) {
        return RunesmithClass.ID.equalsIgnoreCase(classes.profile(player).classId());
    }

    private boolean restrictedAnvil(Inventory top, Player player) {
        if (!(top instanceof AnvilInventory)) return false;
        ItemStack right = top.getItem(1);
        return right != null && !right.isEmpty() && !enchanter(player);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void takeAnvilResult(InventoryClickEvent event) {
        if (event.getRawSlot() == 2 && event.getWhoClicked() instanceof Player player
                && restrictedAnvil(event.getView().getTopInventory(), player)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        if (event.getView().getPlayer() instanceof Player player && restrictedAnvil(event.getInventory(), player)) {
            event.setResult(null);
            return;
        }
        if (!enabled()) {
            return;
        }
        ItemStack result = event.getResult();
        if (result == null || !result.hasItemMeta()) {
            return;
        }
        ItemMeta meta = result.getItemMeta();
        boolean changed = false;
        for (Map.Entry<Enchantment, Integer> e : new LinkedHashMap<>(meta.getEnchants()).entrySet()) {
            Integer runeLevel = runeGrantedLevel(result, e.getKey());
            int allowed = runeLevel != null ? runeLevel : cap(e.getKey());
            int tableLevel = Math.max(earned(event.getInventory().getItem(0), e.getKey()),
                    earned(event.getInventory().getItem(1), e.getKey()));
            if (tableLevel > 0) {
                allowed = Math.max(allowed, tableLevel);
                meta.getPersistentDataContainer().set(trimKey(e.getKey()), PersistentDataType.INTEGER,
                        Math.min(tableLevel, e.getValue()));
                changed = true;
            }
            if (allowed <= 0) {
                meta.removeEnchant(e.getKey());
                changed = true;
            } else if (e.getValue() > allowed) {
                meta.addEnchant(e.getKey(), allowed, true);
                changed = true;
            }
        }
        if (meta instanceof EnchantmentStorageMeta stored) {
            for (Map.Entry<Enchantment, Integer> e : new LinkedHashMap<>(stored.getStoredEnchants()).entrySet()) {
                Integer runeLevel = runeGrantedLevel(result, e.getKey());
                int allowed = runeLevel != null ? runeLevel : cap(e.getKey());
                if (allowed <= 0) {
                    stored.removeStoredEnchant(e.getKey());
                    changed = true;
                } else if (e.getValue() > allowed) {
                    stored.addStoredEnchant(e.getKey(), allowed, true);
                    changed = true;
                }
            }
        }
        if (changed) {
            result.setItemMeta(meta);
            event.setResult(result);
        }
    }

    @EventHandler
    public void onVillagerTrade(VillagerAcquireTradeEvent event) {
        if (!enabled()) {
            return;
        }
        MerchantRecipe recipe = event.getRecipe();
        MerchantRecipe replacement = cappedTrade(recipe);
        if (replacement != null) event.setRecipe(replacement);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMerchantOpen(InventoryOpenEvent event) {
        if (!enabled() || !(event.getInventory() instanceof MerchantInventory inventory)) return;
        var merchant = inventory.getMerchant();
        for (int i = 0; i < merchant.getRecipeCount(); i++) {
            MerchantRecipe replacement = cappedTrade(merchant.getRecipe(i));
            if (replacement != null) merchant.setRecipe(i, replacement);
        }
    }

    private MerchantRecipe cappedTrade(MerchantRecipe recipe) {
        ItemStack result = recipe.getResult();
        if (!clampStack(result)) return null;
        MerchantRecipe replacement = new MerchantRecipe(result, recipe.getUses(), recipe.getMaxUses(),
                recipe.hasExperienceReward(), recipe.getVillagerExperience(), recipe.getPriceMultiplier(),
                recipe.getDemand(), recipe.getSpecialPrice(), recipe.shouldIgnoreDiscounts());
        replacement.setIngredients(recipe.getIngredients());
        return replacement;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMobDrops(EntityDeathEvent event) {
        if (!enabled() || event.getEntity() instanceof Player) return;
        event.getDrops().forEach(this::clampStack);
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!enabled()) return;
        PlayerInventory inventory = event.getPlayer().getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) normalizeSlot(inventory, slot);
    }

    @EventHandler
    public void onSlotChange(PlayerInventorySlotChangeEvent event) {
        if (!enabled()) return;
        Player player = event.getPlayer();
        int raw = event.getRawSlot();
        if (raw >= 0 && raw < player.getOpenInventory().countSlots()
                && player.getOpenInventory().getInventory(raw) instanceof PlayerInventory inventory) {
            normalizeSlot(inventory, event.getSlot());
        }
    }

    private void normalizeSlot(PlayerInventory inventory, int slot) {
        ItemStack item = inventory.getItem(slot);
        if (clampStack(item)) inventory.setItem(slot, item);
    }

    @EventHandler
    public void onLootGenerate(LootGenerateEvent event) {
        if (!enabled()) {
            return;
        }
        for (ItemStack stack : event.getLoot()) {
            clampStack(stack);
        }
    }

    @EventHandler
    public void onPlayerFish(PlayerFishEvent event) {
        if (!enabled() || event.getState() != PlayerFishEvent.State.CAUGHT_FISH
                || !(event.getCaught() instanceof Item item)) {
            return;
        }
        ItemStack stack = item.getItemStack();
        if (clampStack(stack)) {
            item.setItemStack(stack);
        }
    }

    @EventHandler
    public void onPrepareGrindstone(PrepareGrindstoneEvent event) {
        if (!enabled()) {
            return;
        }
        GrindstoneInventory inv = event.getInventory();
        if (runes.isCursed(inv.getItem(0)) || runes.isCursed(inv.getItem(1))) {
            // Vanilla grindstone can never strip a rune-curse; only the Strip Curse ability can.
            event.setResult(null);
            return;
        }
        ItemStack result = event.getResult();
        if (result != null && clampStack(result)) {
            event.setResult(result);
        }
    }

    // --- Helpers --------------------------------------------------------------------------------

    int trimCap(Enchantment enchant) {
        String key = "enchanting.overrides." + enchant.getKey().getKey();
        int configured = config.raw().getInt(key, config.raw().getInt("enchanting.trim-max-level", 3));
        return isBanned(enchant) ? 0 : Math.min(configured, enchant.getMaxLevel());
    }

    private NamespacedKey trimKey(Enchantment enchant) {
        return new NamespacedKey("ucucraftskills", "table_trim/" + enchant.getKey().getNamespace()
                + "/" + enchant.getKey().getKey());
    }

    private NamespacedKey spentKey(Enchantment enchant) {
        return new NamespacedKey("ucucraftskills", "table_spent/" + enchant.getKey().getNamespace()
                + "/" + enchant.getKey().getKey());
    }

    /** Records a trim-table level and counts the template it consumed. */
    void recordTrim(ItemStack item, Enchantment enchant, int level) {
        item.editMeta(meta -> {
            var pdc = meta.getPersistentDataContainer();
            pdc.set(trimKey(enchant), PersistentDataType.INTEGER, level);
            pdc.set(spentKey(enchant), PersistentDataType.INTEGER,
                    pdc.getOrDefault(spentKey(enchant), PersistentDataType.INTEGER, 0) + 1);
        });
    }

    /**
     * Templates the trim table consumed for this enchantment on this item, never more than its
     * earned levels. Items trimmed before the count existed get one less than earned, since an
     * ordinary level I may have come from the lapis table.
     */
    int tableTemplatesSpent(ItemStack item, Enchantment enchant) {
        int earned = earned(item, enchant);
        Integer counted = item.getPersistentDataContainer().get(spentKey(enchant), PersistentDataType.INTEGER);
        return counted == null ? Math.max(0, earned - 1) : Math.min(counted, earned);
    }

    private int earned(ItemStack input, Enchantment enchant) {
        if (input == null) return 0;
        int stamp = input.getPersistentDataContainer().getOrDefault(trimKey(enchant),
                PersistentDataType.INTEGER, 0);
        return Math.min(trimCap(enchant), Math.min(stamp, input.getEnchantmentLevel(enchant)));
    }

    void clearTrims(ItemStack item) {
        item.editMeta(meta -> meta.getPersistentDataContainer().getKeys().stream()
                .filter(key -> key.getNamespace().equals("ucucraftskills")
                        && (key.getKey().startsWith("table_trim/") || key.getKey().startsWith("table_spent/")))
                .toList().forEach(meta.getPersistentDataContainer()::remove));
    }

    private boolean enabled() {
        return config.raw().getBoolean("enchanting.enabled", true);
    }

    private int cap(Enchantment enchantment) {
        if (isBanned(enchantment)) return 0;
        int fallback = config.raw().getInt("enchanting.default-max-level", 1);
        int configured = config.raw().getInt("enchanting.overrides." + enchantment.getKey().getKey(), fallback);
        return Math.clamp(configured, 0, 1);
    }

    /**
     * Whether this enchantment is hard-banned ({@code enchanting.banned}): unobtainable by any
     * means, vanilla or rune. Unlike an {@code overrides} entry of 0 — which a rune can still
     * exceed — a banned enchant is refused by {@link com.ucucraft.skills.runes.RunesmithManager}
     * at carve time too, so no path ever grants it.
     */
    public boolean isBanned(Enchantment enchantment) {
        if (enchantment == null) {
            return false;
        }
        String key = enchantment.getKey().getKey();
        return config.raw().getStringList("enchanting.banned").stream().anyMatch(key::equalsIgnoreCase);
    }

    /** The level the item's own rune grants for this exact enchantment, or null if it grants none. */
    private Integer runeGrantedLevel(ItemStack item, Enchantment enchantment) {
        if (item == null || !runes.hasRune(item) || isBanned(enchantment)) {
            return null;
        }
        if (!enchantment.equals(registry.enchantmentOf(item, runes))) {
            return null;
        }
        return Math.min(runes.level(item), enchantment.getMaxLevel());
    }

    /** Keeps specialist levels recorded on the item when it passes between players or inventories. */
    private boolean clampStack(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return false;
        }
        ItemMeta meta = stack.getItemMeta();
        boolean changed = false;
        for (Map.Entry<Enchantment, Integer> e : new LinkedHashMap<>(meta.getEnchants()).entrySet()) {
            int max = cap(e.getKey());
            if (e.getValue() > max) {
                Integer runeLevel = runeGrantedLevel(stack, e.getKey());
                max = Math.max(max, Math.max(runeLevel == null ? 0 : runeLevel, earned(stack, e.getKey())));
            }
            if (max <= 0) {
                meta.removeEnchant(e.getKey());
                changed = true;
            } else if (e.getValue() > max) {
                meta.addEnchant(e.getKey(), max, true);
                changed = true;
            }
        }
        if (meta instanceof EnchantmentStorageMeta stored) {
            for (Map.Entry<Enchantment, Integer> e : new LinkedHashMap<>(stored.getStoredEnchants()).entrySet()) {
                int max = cap(e.getKey());
                if (max <= 0) {
                    stored.removeStoredEnchant(e.getKey());
                    changed = true;
                } else if (e.getValue() > max) {
                    stored.addStoredEnchant(e.getKey(), max, true);
                    changed = true;
                }
            }
        }
        if (changed) {
            stack.setItemMeta(meta);
        }
        return changed;
    }
}
