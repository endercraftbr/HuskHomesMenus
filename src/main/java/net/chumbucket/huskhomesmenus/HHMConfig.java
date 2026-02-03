/*
 * Copyright © 2025 Sorekill
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */

package net.chumbucket.huskhomesmenus;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lightweight config wrapper for HuskHomesMenus.
 * Only exposes settings that are currently used by the codebase.
 */
public final class HHMConfig {

    private final JavaPlugin plugin;

    // Supports legacy & color codes (e.g., "&cHello")
    private static final LegacyComponentSerializer AMP = LegacyComponentSerializer.legacyAmpersand();

    // Cached config values for performance
    private volatile boolean cachedDebug;
    private volatile boolean cachedProxyEnabled;
    private volatile String cachedBackendName;
    private volatile String cachedPrefix;
    private volatile Set<String> cachedDisabledWorlds;
    // -----------------------------------------------------------------
    // Cached menu values (read once)
    // -----------------------------------------------------------------
    private volatile String cachedHomesTitle;
    private volatile int cachedHomesRows;
    private volatile boolean cachedHomesUseFiller;
    private volatile int cachedHomesLayoutColumns;
    private volatile int cachedHomesTeleportRowStartSlot;
    private volatile int cachedHomesActionRowStartSlot;
    private volatile int cachedHomesActionRowOffsetRows;
    private volatile int cachedHomesLineStrideRows;
    private volatile boolean cachedHomesNavEnabled;
    private volatile int cachedHomesNavPrevSlot;
    private volatile int cachedHomesNavPageSlot;
    private volatile int cachedHomesNavNextSlot;
    private volatile int cachedHomesNavCloseSlot;

    private volatile MenuItemTemplate cachedHomesFillerItem;
    private volatile MenuItemTemplate cachedHomesTeleportItem;
    private volatile MenuItemTemplate cachedHomesEmptyBedItem;
    private volatile MenuItemTemplate cachedHomesEmptyActionItem;
    private volatile MenuItemTemplate cachedHomesDeleteActionItem;

    private volatile String cachedWarpsTitle;
    private volatile int cachedWarpsRows;
    private volatile boolean cachedWarpsUseFiller;
    private volatile boolean cachedWarpsNavEnabled;
    private volatile int cachedWarpsNavPrevSlot;
    private volatile int cachedWarpsNavPageSlot;
    private volatile int cachedWarpsNavNextSlot;
    private volatile int cachedWarpsNavCloseSlot;

    private volatile MenuItemTemplate cachedWarpsFillerItem;
    private volatile MenuItemTemplate cachedWarpsTeleportItem;
    private volatile MenuItemTemplate cachedWarpsLockedItem;
    private volatile MenuItemTemplate cachedWarpsEmptyItem;

    private final Map<MenuItemTemplate, ItemStack> staticItemCache = new ConcurrentHashMap<>();

    /**
     * Build (and cache) an ItemStack for a template that does not need runtime placeholders.
     * Returns a defensive clone so callers can mutate safely.
     */
    public ItemStack buildStaticItem(MenuItemTemplate t) {
        if (t == null) return null;
        ItemStack s = staticItemCache.computeIfAbsent(t, k -> {
            try {
                ItemStack it = buildItem(k, Map.of());
                return it == null ? new ItemStack(org.bukkit.Material.AIR) : it;
            } catch (Throwable ex) {
                return new ItemStack(org.bukkit.Material.AIR);
            }
        });
        return s == null ? null : s.clone();
    }

    public HHMConfig(JavaPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        reloadCache();
    }

    public void reloadCache() {
        this.cachedDebug = plugin.getConfig().getBoolean("debug", false);
        this.cachedProxyEnabled = plugin.getConfig().getBoolean("proxy.enabled", false);
        this.cachedBackendName = plugin.getConfig().getString("backend_name", "backend");
        this.cachedPrefix = plugin.getConfig().getString("messages.prefix", "");

        List<String> disabledList = plugin.getConfig().getStringList("disabled_worlds");
        if (disabledList == null || disabledList.isEmpty()) {
            this.cachedDisabledWorlds = Collections.emptySet();
        } else {
            Set<String> set = new HashSet<>();
            for (String w : disabledList) {
                if (w != null && !w.isBlank()) set.add(w.trim().toLowerCase(Locale.ROOT));
            }
            this.cachedDisabledWorlds = Collections.unmodifiableSet(set);
        }

        // Homes
        this.cachedHomesTitle = plugin.getConfig().getString("menus.homes.title", "&7HOMES");
        this.cachedHomesRows = Math.max(1, Math.min(6, plugin.getConfig().getInt("menus.homes.rows", 4)));
        this.cachedHomesUseFiller = plugin.getConfig().getBoolean("menus.homes.use_filler", false);
        this.cachedHomesLayoutColumns = Math.max(1, Math.min(9, plugin.getConfig().getInt("menus.homes.layout.columns", 5)));
        this.cachedHomesTeleportRowStartSlot = clamp(0, plugin.getConfig().getInt("menus.homes.layout.teleport_row_start_slot", 12), this.cachedHomesRows * 9 - 1);
        this.cachedHomesActionRowStartSlot = clamp(0, plugin.getConfig().getInt("menus.homes.layout.action_row_start_slot", 21), this.cachedHomesRows * 9 - 1);
        this.cachedHomesActionRowOffsetRows = Math.max(1, plugin.getConfig().getInt("menus.homes.layout.action_row_offset_rows", 1));
        this.cachedHomesLineStrideRows = Math.max(1, plugin.getConfig().getInt("menus.homes.layout.line_stride_rows", 2));

        this.cachedHomesNavEnabled = plugin.getConfig().getBoolean("menus.homes.navigation.enabled", true);
        this.cachedHomesNavPrevSlot = plugin.getConfig().getInt("menus.homes.navigation.prev_slot", 29);
        this.cachedHomesNavPageSlot = plugin.getConfig().getInt("menus.homes.navigation.page_slot", 31);
        this.cachedHomesNavNextSlot = plugin.getConfig().getInt("menus.homes.navigation.next_slot", 33);
        this.cachedHomesNavCloseSlot = plugin.getConfig().getInt("menus.homes.navigation.close_slot", 35);

        this.cachedHomesFillerItem = MenuItemTemplate.fromSection(
            plugin.getConfig().getConfigurationSection("menus.homes.filler"),
            new MenuItemTemplate(Material.GRAY_STAINED_GLASS_PANE, " ", Collections.emptyList(), false, 0)
        );

        this.cachedHomesTeleportItem = MenuItemTemplate.fromSection(
            plugin.getConfig().getConfigurationSection("menus.homes.home_items.teleport"),
            new MenuItemTemplate(Material.BLUE_BED, "&f%home_name%", List.of("&7Click to teleport"), false, 0)
        );

        this.cachedHomesEmptyBedItem = MenuItemTemplate.fromSection(
            plugin.getConfig().getConfigurationSection("menus.homes.home_items.empty_bed"),
            new MenuItemTemplate(Material.WHITE_BED, " ", Collections.emptyList(), false, 0)
        );

        this.cachedHomesEmptyActionItem = MenuItemTemplate.fromSection(
            plugin.getConfig().getConfigurationSection("menus.homes.home_items.empty_action"),
            new MenuItemTemplate(Material.GRAY_DYE, "&fNO HOME SET", List.of("&7- Click to save your location"), false, 0)
        );

        this.cachedHomesDeleteActionItem = MenuItemTemplate.fromSection(
            plugin.getConfig().getConfigurationSection("menus.homes.home_items.delete_action"),
            new MenuItemTemplate(Material.LIGHT_BLUE_DYE, "&b%home_name%", List.of("&fClick to delete %home_name%"), false, 0)
        );

        // Warps
        this.cachedWarpsTitle = plugin.getConfig().getString("menus.warps.title", "&8Warps");
        this.cachedWarpsRows = Math.max(1, Math.min(6, plugin.getConfig().getInt("menus.warps.rows", 4)));
        this.cachedWarpsUseFiller = plugin.getConfig().getBoolean("menus.warps.use_filler", false);

        this.cachedWarpsNavEnabled = plugin.getConfig().getBoolean("menus.warps.navigation.enabled", true);
        this.cachedWarpsNavPrevSlot = plugin.getConfig().getInt("menus.warps.navigation.prev_slot", 29);
        this.cachedWarpsNavPageSlot = plugin.getConfig().getInt("menus.warps.navigation.page_slot", 31);
        this.cachedWarpsNavNextSlot = plugin.getConfig().getInt("menus.warps.navigation.next_slot", 33);
        this.cachedWarpsNavCloseSlot = plugin.getConfig().getInt("menus.warps.navigation.close_slot", 35);

        this.cachedWarpsFillerItem = MenuItemTemplate.fromSection(
            plugin.getConfig().getConfigurationSection("menus.warps.filler"),
            new MenuItemTemplate(Material.GRAY_STAINED_GLASS_PANE, " ", Collections.emptyList(), false, 0)
        );

        this.cachedWarpsTeleportItem = MenuItemTemplate.fromSection(
            plugin.getConfig().getConfigurationSection("menus.warps.warp_items.teleport"),
            new MenuItemTemplate(Material.ENDER_PEARL, "&b%warp_name%", List.of("&7Click to warp"), false, 0)
        );

        this.cachedWarpsLockedItem = MenuItemTemplate.fromSection(
            plugin.getConfig().getConfigurationSection("menus.warps.warp_items.locked"),
            new MenuItemTemplate(Material.BARRIER, "&c%warp_name%", List.of("&7You don't have permission."), false, 0)
        );

        this.cachedWarpsEmptyItem = MenuItemTemplate.fromSection(
            plugin.getConfig().getConfigurationSection("menus.warps.warp_items.empty"),
            new MenuItemTemplate(Material.GRAY_DYE, "&7No warps available", Collections.emptyList(), false, 0)
        );
    }

    public boolean debug() {
        return cachedDebug;
    }

    public boolean proxyEnabled() {
        return cachedProxyEnabled;
    }

    public String backendName() {
        return cachedBackendName;
    }

    /**
     * Prefix as a legacy-colored String (kept for backwards compatibility).
     */
    public String prefix() {
        return color(cachedPrefix);
    }

    /**
     * Prefix as a Component (preferred for sendMessage(Component)).
     * Honors italics only if the config explicitly sets it using &o/§o.
     */
    public Component prefixComponent() {
        return legacyToComponentNoItalic(plugin.getConfig().getString("messages.prefix", ""));
    }

    /**
     * Returns true if the given world is in the disabled_worlds list (case-insensitive).
     */
    public boolean isWorldDisabled(World world) {
        if (world == null) return false;
        return isWorldDisabled(world.getName());
    }

    /**
     * Returns true if the given world name is in the disabled_worlds list (case-insensitive).
     */
    public boolean isWorldDisabled(String worldName) {
        if (worldName == null || worldName.isBlank()) return false;
        Set<String> set = cachedDisabledWorlds;
        return set != null && !set.isEmpty() && set.contains(worldName.trim().toLowerCase(Locale.ROOT));
    }

    /**
     * Sends the disabled-world message to the player if messages.disabled_world.enabled is true.
     */
    public void sendDisabledWorldMessage(Player p) {
        if (p == null) return;
        if (!plugin.getConfig().getBoolean("messages.disabled_world.enabled", true)) return;
        String text = plugin.getConfig().getString("messages.disabled_world.text", "&cVocê não pode usar este comando aqui.");
        if (text == null || text.isBlank()) return;
        p.sendMessage(prefixComponent().append(legacyToComponentNoItalic(text)));
    }

    public boolean isEnabled(String enabledPath, boolean def) {
        return plugin.getConfig().getBoolean(enabledPath, def);
    }

    public String raw(String path, String def) {
        return plugin.getConfig().getString(path, def);
    }

    /**
     * Message with prefix as a legacy-colored String (kept for backwards compatibility).
     */
    public String msgWithPrefix(String path, String def) {
        return prefix() + color(plugin.getConfig().getString(path, def));
    }

    /**
     * Message with prefix as a Component (preferred for sendMessage(Component)).
     * Honors italics only if the config explicitly sets it using &o/§o.
     */
    public Component msgWithPrefixComponent(String path, String def) {
        Component pfx = prefixComponent();
        Component msg = legacyToComponentNoItalic(plugin.getConfig().getString(path, def));
        return pfx.append(msg);
    }

    /**
     * Converts legacy &-colored text into a normalized legacy-colored String.
     */
    public String color(String s) {
        if (s == null) return "";
        return AMP.serialize(AMP.deserialize(s));
    }

    /**
     * Converts legacy &-colored text into a Component.
     * Honors italics only if explicitly requested using &o/§o.
     */
    public Component colorComponent(String s) {
        return legacyToComponentNoItalic(s);
    }

    public ConfigurationSection section(String path) {
        return plugin.getConfig().getConfigurationSection(path);
    }

    private static int clamp(int min, int val, int max) {
        if (val < min) return min;
        if (val > max) return max;
        return val;
    }

    // ---------------------------------------------------------------------
    // Homes menu config helpers
    // ---------------------------------------------------------------------

    public boolean homesMenuEnabled() {
        return plugin.getConfig().getBoolean("menus.homes.enabled", true);
    }

    public String homesTitle() {
        return cachedHomesTitle;
    }

    public int homesRows() {
        return cachedHomesRows;
    }

    public boolean homesUseFiller() {
        return cachedHomesUseFiller;
    }

    public MenuItemTemplate homesFillerItem() {
        return cachedHomesFillerItem;
    }

    // Layout
    public int homesLayoutColumns() {
        return cachedHomesLayoutColumns;
    }

    public int homesTeleportRowStartSlot() {
        return cachedHomesTeleportRowStartSlot;
    }

    public int homesActionRowStartSlot() {
        return cachedHomesActionRowStartSlot;
    }

    public int homesActionRowOffsetRows() {
        return cachedHomesActionRowOffsetRows;
    }

    public int homesLineStrideRows() {
        return cachedHomesLineStrideRows;
    }

    // Home item templates

    /** Bed shown when a home EXISTS (click to teleport). */
    public MenuItemTemplate homesTeleportItem() {
        return cachedHomesTeleportItem;
    }

    /** Bed shown when a home does NOT exist (above the empty_action item). */
    public MenuItemTemplate homesEmptyBedItem() {
        return cachedHomesEmptyBedItem;
    }

    /** Action shown when NO home exists (save location). */
    public MenuItemTemplate homesEmptyActionItem() {
        return cachedHomesEmptyActionItem;
    }

    /** Action shown when home exists (delete). */
    public MenuItemTemplate homesDeleteActionItem() {
        return cachedHomesDeleteActionItem;
    }

    // Navigation
    public boolean homesNavEnabled() {
        return cachedHomesNavEnabled;
    }

    public int homesNavPrevSlot() { return cachedHomesNavPrevSlot; }
    public int homesNavPageSlot() { return cachedHomesNavPageSlot; }
    public int homesNavNextSlot() { return cachedHomesNavNextSlot; }
    public int homesNavCloseSlot() { return cachedHomesNavCloseSlot; }

    public MenuItemTemplate homesNavPrevItem() {
        return MenuItemTemplate.fromSection(
                plugin.getConfig().getConfigurationSection("menus.homes.navigation.prev_item"),
                new MenuItemTemplate(Material.ARROW, "&ePrevious", List.of("&7Go to page %prev_page%"), false, 0)
        );
    }

    public MenuItemTemplate homesNavPageItem() {
        return MenuItemTemplate.fromSection(
                plugin.getConfig().getConfigurationSection("menus.homes.navigation.page_item"),
                new MenuItemTemplate(Material.PAPER, "&fPage &a%page%&f/&a%pages%", List.of("&7Max homes: &f%max_homes%"), false, 0)
        );
    }

    public MenuItemTemplate homesNavNextItem() {
        return MenuItemTemplate.fromSection(
                plugin.getConfig().getConfigurationSection("menus.homes.navigation.next_item"),
                new MenuItemTemplate(Material.ARROW, "&eNext", List.of("&7Go to page %next_page%"), false, 0)
        );
    }

    public MenuItemTemplate homesNavCloseItem() {
        return MenuItemTemplate.fromSection(
                plugin.getConfig().getConfigurationSection("menus.homes.navigation.close_item"),
                new MenuItemTemplate(Material.BARRIER, "&cClose", List.of("&7Close this menu"), false, 0)
        );
    }

    // ---------------------------------------------------------------------
    // Warps menu config helpers
    // ---------------------------------------------------------------------

    public boolean warpsMenuEnabled() {
        return plugin.getConfig().getBoolean("menus.warps.enabled", true);
    }

    public String warpsTitle() {
        return cachedWarpsTitle;
    }

    public int warpsRows() {
        return cachedWarpsRows;
    }

    public boolean warpsUseFiller() {
        return cachedWarpsUseFiller;
    }

    public MenuItemTemplate warpsFillerItem() {
        return cachedWarpsFillerItem;
    }

    public List<Integer> warpsItemSlots(int rows) {
        List<Integer> slots = plugin.getConfig().getIntegerList("menus.warps.layout.item_slots");
        if (slots == null) return Collections.emptyList();

        int size = Math.max(1, Math.min(6, rows)) * 9;
        List<Integer> out = new ArrayList<>();
        for (Integer s : slots) {
            if (s == null) continue;
            if (s >= 0 && s < size && !out.contains(s)) out.add(s);
        }
        return out;
    }

    public boolean warpsShowLocked() {
        return plugin.getConfig().getBoolean("menus.warps.show_locked_warps", false);
    }

    public MenuItemTemplate warpsTeleportItem() {
        return cachedWarpsTeleportItem;
    }

    public MenuItemTemplate warpsLockedItem() {
        return cachedWarpsLockedItem;
    }

    public MenuItemTemplate warpsEmptyItem() {
        return MenuItemTemplate.fromSection(
                plugin.getConfig().getConfigurationSection("menus.warps.warp_items.empty"),
                new MenuItemTemplate(Material.GRAY_DYE, "&7No warps available", Collections.emptyList(), false, 0)
        );
    }

    // Click behavior for warp items
    public String warpsTeleportClickSound() {
        return plugin.getConfig().getString("menus.warps.warp_items.teleport.click.sound", "");
    }

    public boolean warpsTeleportCloseOnClick() {
        return plugin.getConfig().getBoolean("menus.warps.warp_items.teleport.click.close_menu", true);
    }

    public String warpsLockedClickSound() {
        return plugin.getConfig().getString("menus.warps.warp_items.locked.click.sound", "");
    }

    public boolean warpsLockedCloseOnClick() {
        return plugin.getConfig().getBoolean("menus.warps.warp_items.locked.click.close_menu", false);
    }

    // Navigation
    public boolean warpsNavEnabled() {
        return plugin.getConfig().getBoolean("menus.warps.navigation.enabled", true);
    }

    public int warpsNavPrevSlot() { return cachedWarpsNavPrevSlot; }
    public int warpsNavPageSlot() { return cachedWarpsNavPageSlot; }
    public int warpsNavNextSlot() { return cachedWarpsNavNextSlot; }
    public int warpsNavCloseSlot() { return cachedWarpsNavCloseSlot; }

    public String warpsNavClickSound() {
        return plugin.getConfig().getString("menus.warps.navigation.click_sound", "");
    }

    public MenuItemTemplate warpsNavPrevItem() {
        return MenuItemTemplate.fromSection(
                plugin.getConfig().getConfigurationSection("menus.warps.navigation.prev_item"),
                new MenuItemTemplate(Material.ARROW, "&ePrevious", List.of("&7Go to page %prev_page%"), false, 0)
        );
    }

    public MenuItemTemplate warpsNavPageItem() {
        return MenuItemTemplate.fromSection(
                plugin.getConfig().getConfigurationSection("menus.warps.navigation.page_item"),
                new MenuItemTemplate(Material.PAPER, "&fPage &a%page%&f/&a%pages%", List.of("&7Warps: &f%total_warps%"), false, 0)
        );
    }

    public MenuItemTemplate warpsNavNextItem() {
        return MenuItemTemplate.fromSection(
                plugin.getConfig().getConfigurationSection("menus.warps.navigation.next_item"),
                new MenuItemTemplate(Material.ARROW, "&eNext", List.of("&7Go to page %next_page%"), false, 0)
        );
    }

    public MenuItemTemplate warpsNavCloseItem() {
        return MenuItemTemplate.fromSection(
                plugin.getConfig().getConfigurationSection("menus.warps.navigation.close_item"),
                new MenuItemTemplate(Material.BARRIER, "&cClose", List.of("&7Close this menu"), false, 0)
        );
    }

    // Per-warp override section: menus.warps.warp_overrides.<warpName>
    public ConfigurationSection warpOverrideSection(String warpName) {
        if (warpName == null || warpName.isBlank()) return null;
        return plugin.getConfig().getConfigurationSection("menus.warps.warp_overrides." + warpName);
    }

    // ---------------------------------------------------------------------
    // Item building (no-italics by default, unless explicitly requested)
    // ---------------------------------------------------------------------

    private Component legacyToComponentNoItalic(String legacy) {
        String raw = legacy == null ? "" : legacy;

        // If they explicitly asked for italics in config, don't override it
        boolean wantsItalic = raw.contains("&o") || raw.contains("§o");

        Component c = AMP.deserialize(raw);
        return wantsItalic ? c : c.decoration(TextDecoration.ITALIC, false);
    }

    /**
     * Build an ItemStack from a template + placeholders.
     * Placeholders are applied to name and lore.
     */
    public ItemStack buildItem(MenuItemTemplate t, Map<String, String> placeholders) {
        if (t == null) return null;

        final Material mat = (t.material() == null) ? Material.STONE : t.material();
        final ItemStack item = new ItemStack(mat);

        final ItemMeta meta = item.getItemMeta();
        if (meta == null) return item;

        final String name = applyPlaceholders(t.name(), placeholders);
        final String safeName = (name == null || name.isBlank()) ? " " : name;

        meta.displayName(legacyToComponentNoItalic(safeName));

        final List<String> rawLore = (t.lore() == null) ? Collections.emptyList() : t.lore();
        if (!rawLore.isEmpty()) {
            final List<Component> loreComponents = new ArrayList<>(rawLore.size());
            for (String line : rawLore) {
                String applied = applyPlaceholders(line, placeholders);
                if (applied != null && !applied.isBlank()) {
                    loreComponents.add(legacyToComponentNoItalic(applied));
                }
            }
            meta.lore(loreComponents.isEmpty() ? null : loreComponents);
        }

        if (t.customModelData() > 0) {
            try { meta.setCustomModelData(t.customModelData()); } catch (Throwable ignored) {}
        }

        if (t.glow()) applyGlow(meta);

        try { meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES); } catch (Throwable ignored) {}

        item.setItemMeta(meta);
        return item;
    }

    private void applyGlow(ItemMeta meta) {
        try {
            Enchantment ench = resolveGlowEnchantNoDeprecation();
            if (ench == null) return;

            meta.addEnchant(ench, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        } catch (Throwable ignored) {}
    }

    /**
     * Resolve an enchantment for glow WITHOUT referencing deprecated methods/fields at compile time.
     */
    private Enchantment resolveGlowEnchantNoDeprecation() {
        try {
            Field f = Enchantment.class.getField("UNBREAKING");
            Object o = f.get(null);
            if (o instanceof Enchantment e) return e;
        } catch (Throwable ignored) {}

        try {
            Method m = Enchantment.class.getMethod("getByKey", NamespacedKey.class);
            Object o = m.invoke(null, NamespacedKey.minecraft("unbreaking"));
            if (o instanceof Enchantment e) return e;
        } catch (Throwable ignored) {}

        try {
            Method m = Enchantment.class.getMethod("getByName", String.class);
            Object o = m.invoke(null, "UNBREAKING");
            if (o instanceof Enchantment e) return e;
        } catch (Throwable ignored) {}

        return null;
    }

    private String applyPlaceholders(String s, Map<String, String> ph) {
        if (s == null) return "";
        String out = s;
        if (ph != null && !ph.isEmpty()) {
            for (Map.Entry<String, String> e : ph.entrySet()) {
                String k = e.getKey();
                if (k == null) continue;
                String v = e.getValue();
                out = out.replace(k, v == null ? "" : v);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------------
    // Template
    // ---------------------------------------------------------------------

    public static final class MenuItemTemplate {
        private final Material material;
        private final String name;
        private final List<String> lore;
        private final boolean glow;
        private final int customModelData;

        public MenuItemTemplate(Material material, String name, List<String> lore, boolean glow, int customModelData) {
            this.material = material;
            this.name = name == null ? "" : name;
            this.lore = lore == null ? Collections.emptyList() : Collections.unmodifiableList(new ArrayList<>(lore));
            this.glow = glow;
            this.customModelData = customModelData;
        }

        public Material material() { return material; }
        public String name() { return name; }
        public List<String> lore() { return lore; }
        public boolean glow() { return glow; }
        public int customModelData() { return customModelData; }

        public static MenuItemTemplate fromSection(ConfigurationSection sec, MenuItemTemplate def) {
            if (sec == null) return def;

            Material mat = def.material;
            String matName = sec.getString("material", null);
            if (matName != null && !matName.isBlank()) {
                try { mat = Material.valueOf(matName.toUpperCase(Locale.ROOT)); }
                catch (IllegalArgumentException ignored) {}
            }

            String name = sec.getString("name", def.name);

            List<String> lore = sec.getStringList("lore");
            if (lore == null || lore.isEmpty()) lore = def.lore;

            boolean glow = sec.getBoolean("glow", def.glow);
            int cmd = sec.getInt("custom_model_data", def.customModelData);

            return new MenuItemTemplate(mat, name, lore, glow, cmd);
        }
    }
}
