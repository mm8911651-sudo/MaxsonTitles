// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (C) 2026 maxson10

package maxson.maxsonTitles;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class Items {

    private Items() {
    }

    public static ItemStack build(ConfigurationSection s, boolean glow, String... kv) {
        return build(s, s.getString("name", " "), s.getStringList("lore"), glow, kv);
    }

    /** Материал и свечение — из секции конфига, название и лор — переданные (из языкового файла). */
    public static ItemStack build(ConfigurationSection s, String name, List<String> lore, boolean glow, String... kv) {
        Material m = Material.matchMaterial(s.getString("material", "STONE"));
        if (m == null || m.isAir()) m = Material.STONE;
        return make(m, name, lore, glow || s.getBoolean("glow"), kv);
    }

    public static ItemStack make(Material m, String name, List<String> lore, boolean glow, String... kv) {
        ItemStack item = new ItemStack(m);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Text.color(Text.replace(name, kv)));
        if (lore != null && !lore.isEmpty()) {
            List<Component> out = new ArrayList<>();
            for (String line : lore) out.add(Text.color(Text.replace(line, kv)));
            meta.lore(out);
        }
        // скрытое зачарование (эффект свечения без показа зачарования)
        if (glow) meta.setEnchantmentGlintOverride(true);
        item.setItemMeta(meta);
        return item;
    }
}
