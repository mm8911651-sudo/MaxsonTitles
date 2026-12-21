// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (C) 2026 maxson10

package maxson.maxsonTitles;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.*;

public class TitleManager {

    public static class PlayerData {
        public final Set<String> titles = new LinkedHashSet<>();
        public String active;
        public int talons;
        public String custom; // личный титул игрока (внешний вид)
    }

    /** Идентификатор личного титула в меню/active (в обычных названиях символ @ запрещён). */
    public static final String CUSTOM_ID = "@custom";

    private final MaxsonTitles plugin;
    private final Map<String, String> titles = new LinkedHashMap<>();
    private final Map<UUID, PlayerData> players = new HashMap<>();

    private File titlesFile;
    private File dataFile;

    public TitleManager(MaxsonTitles plugin) {
        this.plugin = plugin;
    }

    // ------------------------------------------------------------------ загрузка / сохранение

    public void load() {
        plugin.getDataFolder().mkdirs();
        titlesFile = new File(plugin.getDataFolder(), "titles.yml");
        dataFile = new File(plugin.getDataFolder(), "data.yml");

        titles.clear();
        YamlConfiguration tc = YamlConfiguration.loadConfiguration(titlesFile);
        ConfigurationSection ts = tc.getConfigurationSection("titles");
        if (ts != null) {
            for (String k : ts.getKeys(false)) titles.put(k.toLowerCase(), ts.getString(k, k));
        }

        players.clear();
        YamlConfiguration dc = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection ps = dc.getConfigurationSection("players");
        if (ps != null) {
            for (String k : ps.getKeys(false)) {
                try {
                    UUID id = UUID.fromString(k);
                    PlayerData d = new PlayerData();
                    for (String t : ps.getStringList(k + ".titles")) d.titles.add(t.toLowerCase());
                    d.active = ps.getString(k + ".active");
                    d.talons = ps.getInt(k + ".talons", 0);
                    d.custom = ps.getString(k + ".custom");
                    players.put(id, d);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
    }

    public void saveAll() {
        saveTitles();
        saveData();
    }

    public void saveTitles() {
        YamlConfiguration tc = new YamlConfiguration();
        for (Map.Entry<String, String> e : titles.entrySet()) tc.set("titles." + e.getKey(), e.getValue());
        try {
            tc.save(titlesFile);
        } catch (IOException ex) {
            plugin.getLogger().severe("Не удалось сохранить titles.yml: " + ex.getMessage());
        }
    }

    public void saveData() {
        YamlConfiguration dc = new YamlConfiguration();
        for (Map.Entry<UUID, PlayerData> e : players.entrySet()) {
            PlayerData d = e.getValue();
            if (d.titles.isEmpty() && d.active == null && d.talons == 0 && d.custom == null) continue;
            String p = "players." + e.getKey();
            dc.set(p + ".titles", new ArrayList<>(d.titles));
            dc.set(p + ".active", d.active);
            dc.set(p + ".talons", d.talons);
            dc.set(p + ".custom", d.custom);
        }
        try {
            dc.save(dataFile);
        } catch (IOException ex) {
            plugin.getLogger().severe("Не удалось сохранить data.yml: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ титулы

    public boolean exists(String name) {
        return titles.containsKey(name.toLowerCase());
    }

    public String display(String name) {
        return titles.get(name.toLowerCase());
    }

    /** Внешний вид титула для игрока (учитывает личный титул). */
    public String displayFor(UUID player, String name) {
        if (CUSTOM_ID.equals(name)) return data(player).custom;
        return display(name);
    }

    public List<String> allTitles() {
        return new ArrayList<>(titles.keySet());
    }

    public void create(String name, String display) {
        titles.put(name.toLowerCase(), display);
        saveTitles();
    }

    public void delete(String name) {
        String key = name.toLowerCase();
        titles.remove(key);
        saveTitles();
        for (Map.Entry<UUID, PlayerData> e : players.entrySet()) {
            PlayerData d = e.getValue();
            d.titles.remove(key);
            if (key.equals(d.active)) {
                d.active = null;
                plugin.luckPerms().apply(e.getKey(), null);
            }
        }
        saveData();
    }

    // ------------------------------------------------------------------ данные игроков

    public PlayerData data(UUID id) {
        return players.computeIfAbsent(id, k -> new PlayerData());
    }

    public boolean giveTitle(UUID id, String name) {
        boolean added = data(id).titles.add(name.toLowerCase());
        if (added) saveData();
        return added;
    }

    public boolean takeTitle(UUID id, String name) {
        PlayerData d = data(id);
        String key = name.toLowerCase();
        boolean removed = d.titles.remove(key);
        if (key.equals(d.active)) unequip(id);
        if (removed) saveData();
        return removed;
    }

    public void giveAll(UUID id) {
        data(id).titles.addAll(titles.keySet());
        saveData();
    }

    public void takeAll(UUID id) {
        PlayerData d = data(id);
        d.titles.clear();
        d.custom = null;
        if (d.active != null) unequip(id);
        saveData();
    }

    // ------------------------------------------------------------------ талоны и личный титул

    public void addTalons(UUID id, int amount) {
        data(id).talons += amount;
        saveData();
    }

    /** Забирает до amount талонов, возвращает сколько реально забрано. */
    public int removeTalons(UUID id, int amount) {
        PlayerData d = data(id);
        int removed = Math.min(amount, d.talons);
        d.talons -= removed;
        saveData();
        return removed;
    }

    public void setCustom(UUID id, String display, boolean autoEquip) {
        PlayerData d = data(id);
        d.custom = display;
        saveData();
        if (autoEquip || CUSTOM_ID.equals(d.active)) equip(id, CUSTOM_ID);
    }

    // ------------------------------------------------------------------ надевание в LuckPerms

    public void equip(UUID id, String name) {
        String key = name.toLowerCase();
        String display = displayFor(id, key);
        if (display == null) return;
        PlayerData d = data(id);
        d.active = key;
        saveData();
        String format = plugin.getConfig().getString("luckperms.format", "{title}");
        plugin.luckPerms().apply(id, Text.replace(format, "title", display));
    }

    public void unequip(UUID id) {
        PlayerData d = data(id);
        d.active = null;
        saveData();
        plugin.luckPerms().apply(id, null);
    }
}
