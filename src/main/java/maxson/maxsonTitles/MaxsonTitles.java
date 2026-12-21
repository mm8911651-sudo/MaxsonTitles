// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (C) 2026 maxson10

package maxson.maxsonTitles;

import net.kyori.adventure.text.Component;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class MaxsonTitles extends JavaPlugin {

    private Lang lang;
    private LuckPermsHook luckPerms;
    private TitleManager titleManager;
    private MenuManager menuManager;
    private CustomTitleDialog customDialog;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        lang = new Lang(this);
        lang.load();

        luckPerms = new LuckPermsHook(this);
        if (!luckPerms.setup()) {
            getLogger().severe("LuckPerms не найден! Плагин отключается.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        titleManager = new TitleManager(this);
        titleManager.load();

        menuManager = new MenuManager(this);
        getServer().getPluginManager().registerEvents(menuManager, this);
        customDialog = new CustomTitleDialog(this);

        MTitlesCommand cmd = new MTitlesCommand(this);
        PluginCommand pc = getCommand("mtitles");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }
    }

    @Override
    public void onDisable() {
        if (titleManager != null) titleManager.saveAll();
    }

    public void reload() {
        reloadConfig();
        lang.load();
    }

    public Lang lang() {
        return lang;
    }

    public LuckPermsHook luckPerms() {
        return luckPerms;
    }

    public TitleManager titles() {
        return titleManager;
    }

    public MenuManager menus() {
        return menuManager;
    }

    public CustomTitleDialog customDialog() {
        return customDialog;
    }

    /** Включены ли личные титулы (custom.enabled в config.yml). Читается при каждом вызове, поэтому работает с /mtitles reload. */
    public boolean customEnabled() {
        return getConfig().getBoolean("custom.enabled", true);
    }

    /** Сообщение из языкового файла с префиксом. kv — пары плейсхолдер/значение. */
    public Component msg(String key, String... kv) {
        String prefix = lang.get("messages.prefix", "");
        String raw = lang.get("messages." + key, "&cMissing message: " + key);
        return Text.color(prefix + Text.replace(raw, kv));
    }
}
