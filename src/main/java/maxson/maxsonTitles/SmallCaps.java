// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (C) 2026 maxson10

package maxson.maxsonTitles;

import java.util.HashMap;
import java.util.Map;

/** Преобразование текста в «малые заглавные» (smallcaps) для русских и английских букв. */
public final class SmallCaps {

    private static final Map<Integer, Integer> MAP = new HashMap<>();

    static {
        // русский: А ᴀ, Б б, В ʙ, ...
        add("АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯ",
            "ᴀбʙгдᴇёжзийᴋлᴍʜᴏпᴘᴄᴛʏɸхцчшщъыьэюя");
        // английский: A ᴀ, B ʙ, C ᴄ, ...
        add("ABCDEFGHIJKLMNOPQRSTUVWXYZ",
            "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀѕᴛᴜᴠᴡxʏᴢ");
    }

    private SmallCaps() {
    }

    private static void add(String from, String to) {
        if (from.length() != to.length()) throw new IllegalStateException("SmallCaps: разная длина таблиц");
        for (int i = 0; i < from.length(); i++) {
            char f = from.charAt(i);
            int t = to.charAt(i);
            MAP.put((int) f, t);
            MAP.put((int) Character.toLowerCase(f), t);
        }
    }

    public static String convert(String text) {
        StringBuilder sb = new StringBuilder();
        text.codePoints().forEach(cp -> sb.appendCodePoint(MAP.getOrDefault(cp, cp)));
        return sb.toString();
    }
}
