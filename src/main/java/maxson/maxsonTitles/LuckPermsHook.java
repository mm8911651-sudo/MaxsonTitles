// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (C) 2026 maxson10

package maxson.maxsonTitles;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.MetaNode;
import net.luckperms.api.node.types.PrefixNode;
import net.luckperms.api.node.types.SuffixNode;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.UUID;

public class LuckPermsHook {

    private final MaxsonTitles plugin;
    private LuckPerms lp;

    public LuckPermsHook(MaxsonTitles plugin) {
        this.plugin = plugin;
    }

    public boolean setup() {
        RegisteredServiceProvider<LuckPerms> rsp = Bukkit.getServicesManager().getRegistration(LuckPerms.class);
        if (rsp == null) return false;
        lp = rsp.getProvider();
        return true;
    }

    /**
     * Ставит титул игроку в LuckPerms (value = null — убрать титул).
     * Работает и для оффлайн-игроков.
     */
    public void apply(UUID uuid, String value) {
        FileConfiguration cfg = plugin.getConfig();
        final String mode = cfg.getString("luckperms.mode", "SUFFIX").toUpperCase();
        final int priority = cfg.getInt("luckperms.priority", 100);
        final String key = cfg.getString("luckperms.meta-key", "title");

        lp.getUserManager().modifyUser(uuid, user -> {
            switch (mode) {
                case "PREFIX" -> {
                    user.data().clear(NodeType.PREFIX.predicate(n -> n.getPriority() == priority));
                    if (value != null) user.data().add(PrefixNode.builder(value, priority).build());
                }
                case "META" -> {
                    user.data().clear(NodeType.META.predicate(n -> n.getMetaKey().equals(key)));
                    if (value != null) user.data().add(MetaNode.builder(key, value).build());
                }
                default -> {
                    user.data().clear(NodeType.SUFFIX.predicate(n -> n.getPriority() == priority));
                    if (value != null) user.data().add(SuffixNode.builder(value, priority).build());
                }
            }
        }).exceptionally(ex -> {
            plugin.getLogger().warning("Ошибка LuckPerms: " + ex.getMessage());
            return null;
        });
    }
}
