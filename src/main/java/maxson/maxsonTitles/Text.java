// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (C) 2026 maxson10

package maxson.maxsonTitles;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.regex.Pattern;

/** Работа с цветами: &-коды, HEX в форматах &#RRGGBB и <#RRGGBB>. */
public final class Text {

    private static final LegacyComponentSerializer SERIALIZER = LegacyComponentSerializer.builder()
            .character('&')
            .hexColors()
            .build();

    private static final Pattern HEX_TAG = Pattern.compile("<#([A-Fa-f0-9]{6})>");

    private Text() {
    }

    public static Component color(String s) {
        if (s == null) return Component.empty();
        s = HEX_TAG.matcher(s).replaceAll("&#$1");
        return SERIALIZER.deserialize(s).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    /** Заменяет плейсхолдеры вида {key}. kv — пары: ключ, значение. */
    public static String replace(String s, String... kv) {
        if (s == null) return "";
        for (int i = 0; i + 1 < kv.length; i += 2) {
            s = s.replace("{" + kv[i] + "}", kv[i + 1] == null ? "" : kv[i + 1]);
        }
        return s;
    }
}
