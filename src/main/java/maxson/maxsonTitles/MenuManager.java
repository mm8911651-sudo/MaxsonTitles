// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (C) 2026 maxson10

package maxson.maxsonTitles;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class MenuManager implements Listener {

    private static final int SIZE = 27;
    private static final int TITLES_SIZE = 45;
    private static final int TITLES_PER_PAGE = 36; // 4 верхних ряда + нижний ряд управления

    private final MaxsonTitles plugin;

    public MenuManager(MaxsonTitles plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------ holders

    abstract static class MenuHolder implements InventoryHolder {
        Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    static class MainHolder extends MenuHolder {
    }

    static class TitlesHolder extends MenuHolder {
        int page;
        final String[] slots = new String[TITLES_SIZE];
    }

    // ------------------------------------------------------------------ helpers

    private FileConfiguration cfg() {
        return plugin.getConfig();
    }

    private Inventory create(MenuHolder h, String titlePath, String... kv) {
        return create(h, SIZE, titlePath, kv);
    }

    private Inventory create(MenuHolder h, int size, String titlePath, String... kv) {
        String title = Text.replace(plugin.lang().get(titlePath, "Menu"), kv);
        Inventory inv = Bukkit.createInventory(h, size, Text.color(title));
        h.inv = inv;
        return inv;
    }

    private void put(Inventory inv, String path, boolean glow, String... kv) {
        ConfigurationSection s = cfg().getConfigurationSection(path);
        if (s == null) return;
        putAt(inv, path, s.getInt("slot", -1), glow, kv);
    }

    private void putAt(Inventory inv, String path, int slot, boolean glow, String... kv) {
        ConfigurationSection s = cfg().getConfigurationSection(path);
        if (s == null) return;
        if (slot < 0 || slot >= inv.getSize()) return;
        inv.setItem(slot, Items.build(s,
                plugin.lang().get(path + ".name", " "),
                plugin.lang().list(path + ".lore"),
                glow, kv));
    }

    private int slotOf(String path) {
        return cfg().getInt(path + ".slot", -1);
    }

    /** Слот кнопки «Мои титулы»: свой, если личные титулы выключены. */
    private int titlesItemSlot() {
        String path = "menus.main.titles-item";
        int normal = slotOf(path);
        return plugin.customEnabled() ? normal : cfg().getInt(path + ".slot-custom-disabled", normal);
    }

    private void fill(Inventory inv) {
        ConfigurationSection s = cfg().getConfigurationSection("menus.filler");
        if (s == null || !s.getBoolean("enabled", true)) return;
        ItemStack filler = Items.build(s, false);
        for (int i = 0; i < inv.getSize(); i++) {
            if (inv.getItem(i) == null) inv.setItem(i, filler);
        }
    }

    // ------------------------------------------------------------------ открытие меню

    public void openMain(Player p) {
        MainHolder h = new MainHolder();
        Inventory inv = create(h, "menus.main.title");
        putAt(inv, "menus.main.titles-item", titlesItemSlot(), false);
        if (plugin.customEnabled()) {
            put(inv, "menus.main.custom-item", false,
                    "max", String.valueOf(cfg().getInt("custom.max-length", 14)),
                    "cost", String.valueOf(cfg().getInt("custom.cost", 1)),
                    "balance", String.valueOf(plugin.titles().data(p.getUniqueId()).talons));
        }
        fill(inv);
        p.openInventory(inv);
    }

    public void openTitles(Player p, int page) {
        TitleManager tm = plugin.titles();
        TitleManager.PlayerData d = tm.data(p.getUniqueId());
        List<String> all = tm.allTitles();
        // личный титул — в конце списка (скрыт, если личные титулы выключены в конфиге)
        if (d.custom != null && plugin.customEnabled()) all.add(TitleManager.CUSTOM_ID);

        int pages = Math.max(1, (int) Math.ceil(all.size() / (double) TITLES_PER_PAGE));
        page = Math.max(0, Math.min(page, pages - 1));

        TitlesHolder h = new TitlesHolder();
        h.page = page;
        Inventory inv = create(h, TITLES_SIZE, "menus.titles.title", "page", String.valueOf(page + 1), "pages", String.valueOf(pages));

        Material mat = Material.matchMaterial(cfg().getString("menus.titles.title-item.material", "NAME_TAG"));
        if (mat == null) mat = Material.NAME_TAG;

        int start = page * TITLES_PER_PAGE;
        for (int i = 0; i < TITLES_PER_PAGE && start + i < all.size(); i++) {
            String id = all.get(start + i);
            String display = tm.displayFor(p.getUniqueId(), id);
            boolean owned = d.titles.contains(id) || id.equals(TitleManager.CUSTOM_ID);
            boolean active = id.equals(d.active);

            String lorePath = active ? "lore-equipped" : owned ? "lore-owned" : "lore-locked";
            List<String> lore = plugin.lang().list("menus.titles.title-item." + lorePath);

            // доступен -> скрытое зачарование, недоступен -> без него
            inv.setItem(i, Items.make(mat, display, lore, owned, "title", display, "id", id));
            h.slots[i] = id;
        }

        put(inv, "menus.titles.prev-item", false, "page", String.valueOf(page + 1), "pages", String.valueOf(pages));
        put(inv, "menus.titles.next-item", false, "page", String.valueOf(page + 1), "pages", String.valueOf(pages));
        put(inv, "menus.titles.back-item", false);
        put(inv, "menus.titles.remove-item", false);
        fill(inv);
        p.openInventory(inv);
    }

    // ------------------------------------------------------------------ события

    @EventHandler
    public void onDrag(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof MenuHolder) e.setCancelled(true);
    }

    @EventHandler
    public void onClick(InventoryClickEvent e) {
        Inventory top = e.getView().getTopInventory();
        if (!(top.getHolder() instanceof MenuHolder holder)) return;
        e.setCancelled(true);

        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == null || e.getClickedInventory() != top) return;

        int slot = e.getSlot();

        if (holder instanceof MainHolder) {
            if (slot == titlesItemSlot()) openTitles(p, 0);
            else if (plugin.customEnabled() && slot == slotOf("menus.main.custom-item")
                    && e.getClick() == ClickType.LEFT) handleCustom(p);

        } else if (holder instanceof TitlesHolder th) {
            handleTitles(p, th, slot);
        }
    }

    private void handleCustom(Player p) {
        if (!plugin.customEnabled()) {
            p.sendMessage(plugin.msg("custom-disabled"));
            return;
        }
        if (!p.hasPermission("mtitles.custom")) {
            p.sendMessage(plugin.msg("no-permission"));
            return;
        }
        int cost = cfg().getInt("custom.cost", 1);
        if (plugin.titles().data(p.getUniqueId()).talons < cost) {
            p.sendMessage(plugin.msg("no-talons", "cost", String.valueOf(cost)));
            return;
        }
        p.closeInventory();
        plugin.customDialog().open(p, "", cfg().getString("custom.default-color", "#BD14D7"), "", "", false);
    }

    private void handleTitles(Player p, TitlesHolder th, int slot) {
        TitleManager tm = plugin.titles();

        if (slot == slotOf("menus.titles.prev-item")) {
            openTitles(p, th.page - 1);
            return;
        }
        if (slot == slotOf("menus.titles.next-item")) {
            openTitles(p, th.page + 1);
            return;
        }
        if (slot == slotOf("menus.titles.back-item")) {
            openMain(p);
            return;
        }
        if (slot == slotOf("menus.titles.remove-item")) {
            if (tm.data(p.getUniqueId()).active == null) {
                p.sendMessage(plugin.msg("no-active-title"));
            } else {
                tm.unequip(p.getUniqueId());
                p.sendMessage(plugin.msg("title-unequipped"));
                openTitles(p, th.page);
            }
            return;
        }

        if (slot < 0 || slot >= TITLES_PER_PAGE) return;
        String id = th.slots[slot];
        if (id == null) return;

        TitleManager.PlayerData d = tm.data(p.getUniqueId());
        String display = tm.displayFor(p.getUniqueId(), id);
        if (display == null) return;

        if (!d.titles.contains(id) && !id.equals(TitleManager.CUSTOM_ID)) {
            p.sendMessage(plugin.msg("title-locked", "title", display));
            return;
        }
        if (id.equals(d.active)) {
            tm.unequip(p.getUniqueId());
            p.sendMessage(plugin.msg("title-unequipped"));
        } else {
            tm.equip(p.getUniqueId(), id);
            p.sendMessage(plugin.msg("title-equipped", "title", display));
        }
        openTitles(p, th.page);
    }
}
