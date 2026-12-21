// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (C) 2026 maxson10

package maxson.maxsonTitles;

import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Окно создания личного титула (Dialog API, клиент 1.21.6+). */
public class CustomTitleDialog {

    private static final Pattern HEX = Pattern.compile("^#?([A-Fa-f0-9]{6})$");

    private final MaxsonTitles plugin;

    public CustomTitleDialog(MaxsonTitles plugin) {
        this.plugin = plugin;
    }

    private Component label(String key) {
        return Text.color(plugin.lang().get("menus.custom-dialog." + key, key));
    }

    /** Открывает окно. Параметры — предзаполненные значения полей. */
    public void open(Player p, String text, String c1, String c2, String c3, boolean small) {
        FileConfiguration cfg = plugin.getConfig();
        int max = cfg.getInt("custom.max-length", 14);
        int cost = cfg.getInt("custom.cost", 1);
        int balance = plugin.titles().data(p.getUniqueId()).talons;
        String[] ph = {"max", String.valueOf(max), "cost", String.valueOf(cost), "balance", String.valueOf(balance)};

        List<DialogBody> body = new ArrayList<>();
        for (String line : plugin.lang().list("menus.custom-dialog.body")) {
            body.add(DialogBody.plainMessage(Text.color(Text.replace(line, ph)), 300));
        }

        List<DialogInput> inputs = new ArrayList<>();
        inputs.add(DialogInput.text("text", label("text-label")).width(300).initial(text).maxLength(max * 2).build());
        inputs.add(DialogInput.text("c1", label("color1-label")).width(300).initial(c1).maxLength(7).build());
        inputs.add(DialogInput.text("c2", label("color2-label")).width(300).initial(c2).maxLength(7).build());
        inputs.add(DialogInput.text("c3", label("color3-label")).width(300).initial(c3).maxLength(7).build());
        inputs.add(DialogInput.bool("small", label("smallcaps-label")).initial(small).build());

        ActionButton confirm = ActionButton.create(
                label("confirm-button"), null, 150,
                DialogAction.customClick((view, audience) -> {
                    String t = view.getText("text");
                    String a = view.getText("c1");
                    String b = view.getText("c2");
                    String c = view.getText("c3");
                    boolean sm = Boolean.TRUE.equals(view.getBoolean("small"));
                    // выполняем в основном потоке сервера
                    Bukkit.getScheduler().runTask(plugin, () -> submit(p, t, a, b, c, sm));
                }, ClickCallback.Options.builder().build()));
        ActionButton cancel = ActionButton.create(label("cancel-button"), null, 150, null);

        Dialog dialog = Dialog.create(factory -> factory.empty()
                .base(DialogBase.builder(label("title")).body(body).inputs(inputs).build())
                .type(DialogType.confirmation(confirm, cancel)));

        p.showDialog(dialog);
    }

    // ------------------------------------------------------------------ обработка

    private void submit(Player p, String text, String c1, String c2, String c3, boolean small) {
        if (!p.isOnline()) return;

        FileConfiguration cfg = plugin.getConfig();
        TitleManager tm = plugin.titles();
        TitleManager.PlayerData d = tm.data(p.getUniqueId());
        int max = cfg.getInt("custom.max-length", 14);
        int cost = cfg.getInt("custom.cost", 1);

        if (!plugin.customEnabled()) {
            p.sendMessage(plugin.msg("custom-disabled"));
            return;
        }
        if (!p.hasPermission("mtitles.custom")) {
            p.sendMessage(plugin.msg("no-permission"));
            return;
        }
        if (d.talons < cost) {
            p.sendMessage(plugin.msg("no-talons", "cost", String.valueOf(cost)));
            return;
        }

        text = text == null ? "" : text.strip();
        c1 = c1 == null ? "" : c1.strip();
        c2 = c2 == null ? "" : c2.strip();
        c3 = c3 == null ? "" : c3.strip();

        // --- текст
        if (text.isEmpty()) {
            retry(p, "custom-empty-text", text, c1, c2, c3, small);
            return;
        }
        if (text.codePointCount(0, text.length()) > max) {
            p.sendMessage(plugin.msg("custom-text-too-long", "max", String.valueOf(max)));
            open(p, text, c1, c2, c3, small);
            return;
        }
        if (!text.codePoints().allMatch(CustomTitleDialog::allowed)) {
            retry(p, "custom-invalid-text", text, c1, c2, c3, small);
            return;
        }

        // --- цвета
        if (c1.isEmpty()) {
            retry(p, "custom-first-color-required", text, c1, c2, c3, small);
            return;
        }
        List<int[]> colors = new ArrayList<>();
        for (String c : new String[]{c1, c2, c3}) {
            if (c.isEmpty()) continue;
            Matcher m = HEX.matcher(c);
            if (!m.matches()) {
                p.sendMessage(plugin.msg("custom-invalid-color", "value", c));
                open(p, text, c1, c2, c3, small);
                return;
            }
            int rgb = Integer.parseInt(m.group(1), 16);
            colors.add(new int[]{(rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255});
        }

        // --- сборка и выдача
        String styled = small ? SmallCaps.convert(text) : text;
        String display = gradient(styled, colors);

        d.talons -= cost;
        tm.setCustom(p.getUniqueId(), display, cfg.getBoolean("custom.auto-equip", true));
        p.sendMessage(plugin.msg("custom-created", "title", display));
    }

    private void retry(Player p, String key, String text, String c1, String c2, String c3, boolean small) {
        p.sendMessage(plugin.msg(key));
        open(p, text, c1, c2, c3, small);
    }

    // ------------------------------------------------------------------ утилиты

    /** Русские/английские буквы, цифры, пробел и эмодзи. */
    private static boolean allowed(int cp) {
        if (cp == ' ') return true;
        if (cp >= '0' && cp <= '9') return true;
        if ((cp >= 'a' && cp <= 'z') || (cp >= 'A' && cp <= 'Z')) return true;
        if ((cp >= 0x0410 && cp <= 0x044F) || cp == 0x0401 || cp == 0x0451) return true;
        return isEmojiLike(cp);
    }

    private static boolean isEmojiLike(int cp) {
        if (cp == 0x200D || cp == 0xFE0F) return true;
        if (cp >= 0x1F000 && cp <= 0x1FAFF) return true;
        return Character.getType(cp) == Character.OTHER_SYMBOL;
    }

    /** Один цвет — просто префикс; 2–3 цвета — плавный градиент по символам (&#RRGGBB). */
    private static String gradient(String text, List<int[]> colors) {
        StringBuilder sb = new StringBuilder();
        if (colors.size() == 1) {
            return sb.append(hex(colors.get(0))).append(text).toString();
        }

        int[] cps = text.codePoints().toArray();
        int n = cps.length;
        int k = colors.size();
        for (int i = 0; i < n; i++) {
            int cp = cps[i];
            // пробелы и эмодзи не красим (чтобы не ломать эмодзи-последовательности)
            if (cp == ' ' || isEmojiLike(cp)) {
                sb.appendCodePoint(cp);
                continue;
            }
            double t = n == 1 ? 0 : (double) i / (n - 1);
            double pos = t * (k - 1);
            int idx = Math.min((int) pos, k - 2);
            double f = pos - idx;
            int[] a = colors.get(idx);
            int[] b = colors.get(idx + 1);
            int[] c = new int[3];
            for (int j = 0; j < 3; j++) c[j] = (int) Math.round(a[j] + (b[j] - a[j]) * f);
            sb.append(hex(c)).appendCodePoint(cp);
        }
        return sb.toString();
    }

    private static String hex(int[] c) {
        return String.format("&#%02X%02X%02X", c[0], c[1], c[2]);
    }
}
