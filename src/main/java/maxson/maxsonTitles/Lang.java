// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (C) 2026 maxson10

package maxson.maxsonTitles;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Языковые файлы: plugins/MaxsonTitles/lang/messages_&lt;код&gt;.yml.
 * Код языка выбирается параметром {@code language} в config.yml.
 * Если ключа нет в файле игрока (например, после обновления плагина), берётся значение из встроенной копии.
 */
public final class Lang {

    private static final String DEFAULT_CODE = "ru";
    private static final String[] BUNDLED = {"ru", "en"};
    private static final Pattern CODE = Pattern.compile("^[a-z0-9_-]{1,16}$");

    private final MaxsonTitles plugin;
    private YamlConfiguration user = new YamlConfiguration();
    private YamlConfiguration bundled;

    public Lang(MaxsonTitles plugin) {
        this.plugin = plugin;
    }

    private static String path(String code) {
        return "lang/messages_" + code + ".yml";
    }

    /** (Пере)загружает выбранный язык. Вызывается при старте и при /mtitles reload. */
    public void load() {
        // кладём встроенные языки в папку плагина, если их там ещё нет
        for (String code : BUNDLED) {
            if (!new File(plugin.getDataFolder(), path(code)).exists()) {
                plugin.saveResource(path(code), false);
            }
        }

        String code = plugin.getConfig().getString("language", DEFAULT_CODE);
        code = code == null ? DEFAULT_CODE : code.trim().toLowerCase(Locale.ROOT);
        if (!CODE.matcher(code).matches()) code = invalid(code);

        File file = new File(plugin.getDataFolder(), path(code));
        if (!file.isFile()) {
            plugin.getLogger().warning("Language file not found: " + path(code) + " — using '" + DEFAULT_CODE + "'.");
            code = DEFAULT_CODE;
            file = new File(plugin.getDataFolder(), path(code));
        }

        user = YamlConfiguration.loadConfiguration(file);
        bundled = readBundled(code);
        if (bundled == null) bundled = readBundled(DEFAULT_CODE);
        plugin.getLogger().info("Language: " + code);
    }

    private String invalid(String code) {
        plugin.getLogger().warning("Invalid language code '" + code + "' — using '" + DEFAULT_CODE + "'.");
        return DEFAULT_CODE;
    }

    private YamlConfiguration readBundled(String code) {
        try (InputStream in = plugin.getResource(path(code))) {
            if (in == null) return null;
            return YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException ex) {
            return null;
        }
    }

    /** Строка по ключу (например, "messages.prefix"). Нет ни в файле, ни во встроенной копии — def. */
    public String get(String path, String def) {
        String v = user.getString(path);
        if (v == null && bundled != null) v = bundled.getString(path);
        return v != null ? v : def;
    }

    /** Список строк по ключу (лор, справка). Нет нигде — пустой список. */
    public List<String> list(String path) {
        if (user.isList(path)) return user.getStringList(path);
        if (bundled != null && bundled.isList(path)) return bundled.getStringList(path);
        return List.of();
    }
}
