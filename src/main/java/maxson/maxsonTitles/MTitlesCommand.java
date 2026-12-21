// SPDX-License-Identifier: LGPL-3.0-only
// Copyright (C) 2026 maxson10

package maxson.maxsonTitles;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public class MTitlesCommand implements CommandExecutor, TabCompleter {

    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_-]{1,128}$");
    private static final List<String> SUBS = List.of(
            "menu", "create", "delete", "tgive", "ttake", "tgiveall", "tremoveall",
            "talongive", "talonremove", "taloninfo", "reload", "help");

    private final MaxsonTitles plugin;

    public MTitlesCommand(MaxsonTitles plugin) {
        this.plugin = plugin;
    }

    private boolean isAdmin(CommandSender s) {
        return s.hasPermission("mtitles.admin");
    }

    private OfflinePlayer findPlayer(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        return Bukkit.getOfflinePlayerIfCached(name);
    }

    private void help(CommandSender sender) {
        for (String line : plugin.lang().list("messages.help")) {
            sender.sendMessage(Text.color(line));
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        TitleManager tm = plugin.titles();

        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            help(sender);
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);

        // ---- /mtitles menu
        if (sub.equals("menu")) {
            if (!(sender instanceof Player p)) {
                sender.sendMessage(plugin.msg("player-only"));
                return true;
            }
            if (!p.hasPermission("mtitles.menu")) {
                p.sendMessage(plugin.msg("no-permission"));
                return true;
            }
            plugin.menus().openMain(p);
            return true;
        }

        if (!SUBS.contains(sub)) {
            help(sender);
            return true;
        }

        if (!isAdmin(sender)) {
            sender.sendMessage(plugin.msg("no-permission"));
            return true;
        }

        switch (sub) {
            case "reload" -> {
                plugin.reload();
                sender.sendMessage(plugin.msg("reloaded"));
            }

            // ---- /mtitles create <назв> <внешний вид>
            case "create" -> {
                if (args.length < 3) {
                    sender.sendMessage(plugin.msg("usage-create"));
                    return true;
                }
                String name = args[1];
                if (!NAME.matcher(name).matches()) {
                    sender.sendMessage(plugin.msg("invalid-name"));
                    return true;
                }
                if (tm.exists(name)) {
                    sender.sendMessage(plugin.msg("title-exists", "name", name));
                    return true;
                }
                String look = String.join(" ", Arrays.copyOfRange(args, 2, args.length));
                tm.create(name, look);
                sender.sendMessage(plugin.msg("title-created", "name", name, "title", look));
            }

            // ---- /mtitles delete <назв>
            case "delete" -> {
                if (args.length < 2) {
                    sender.sendMessage(plugin.msg("usage-delete"));
                    return true;
                }
                if (!tm.exists(args[1])) {
                    sender.sendMessage(plugin.msg("title-not-found", "name", args[1]));
                    return true;
                }
                tm.delete(args[1]);
                sender.sendMessage(plugin.msg("title-deleted", "name", args[1]));
            }

            // ---- /mtitles tgive <ник> <титул>
            case "tgive" -> {
                if (args.length < 3) {
                    sender.sendMessage(plugin.msg("usage-tgive"));
                    return true;
                }
                OfflinePlayer target = findPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(plugin.msg("player-not-found", "player", args[1]));
                    return true;
                }
                if (!tm.exists(args[2])) {
                    sender.sendMessage(plugin.msg("title-not-found", "name", args[2]));
                    return true;
                }
                String display = tm.display(args[2]);
                if (tm.giveTitle(target.getUniqueId(), args[2])) {
                    sender.sendMessage(plugin.msg("title-given", "player", args[1], "title", display));
                    notify(target, plugin.msg("title-received", "title", display));
                } else {
                    sender.sendMessage(plugin.msg("title-already-has", "player", args[1], "title", display));
                }
            }

            // ---- /mtitles ttake <ник> <титул>
            case "ttake" -> {
                if (args.length < 3) {
                    sender.sendMessage(plugin.msg("usage-ttake"));
                    return true;
                }
                OfflinePlayer target = findPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(plugin.msg("player-not-found", "player", args[1]));
                    return true;
                }
                if (!tm.exists(args[2])) {
                    sender.sendMessage(plugin.msg("title-not-found", "name", args[2]));
                    return true;
                }
                String display = tm.display(args[2]);
                if (tm.takeTitle(target.getUniqueId(), args[2])) {
                    sender.sendMessage(plugin.msg("title-taken", "player", args[1], "title", display));
                    notify(target, plugin.msg("title-lost", "title", display));
                } else {
                    sender.sendMessage(plugin.msg("title-not-owned", "player", args[1], "title", display));
                }
            }

            // ---- /mtitles tgiveall <ник>
            case "tgiveall" -> {
                if (args.length < 2) {
                    sender.sendMessage(plugin.msg("usage-tgiveall"));
                    return true;
                }
                OfflinePlayer target = findPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(plugin.msg("player-not-found", "player", args[1]));
                    return true;
                }
                tm.giveAll(target.getUniqueId());
                sender.sendMessage(plugin.msg("all-given", "player", args[1]));
                notify(target, plugin.msg("all-received"));
            }

            // ---- /mtitles tremoveall <ник>
            case "tremoveall" -> {
                if (args.length < 2) {
                    sender.sendMessage(plugin.msg("usage-tremoveall"));
                    return true;
                }
                OfflinePlayer target = findPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(plugin.msg("player-not-found", "player", args[1]));
                    return true;
                }
                tm.takeAll(target.getUniqueId());
                sender.sendMessage(plugin.msg("all-taken", "player", args[1]));
                notify(target, plugin.msg("all-lost"));
            }

            // ---- /mtitles talongive <ник> <кол-во>
            case "talongive" -> {
                if (args.length < 3) {
                    sender.sendMessage(plugin.msg("usage-talongive"));
                    return true;
                }
                OfflinePlayer target = findPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(plugin.msg("player-not-found", "player", args[1]));
                    return true;
                }
                int amount = parsePositive(args[2]);
                if (amount < 1) {
                    sender.sendMessage(plugin.msg("invalid-number", "value", args[2]));
                    return true;
                }
                tm.addTalons(target.getUniqueId(), amount);
                sender.sendMessage(plugin.msg("talon-given", "player", args[1], "amount", String.valueOf(amount),
                        "balance", String.valueOf(tm.data(target.getUniqueId()).talons)));
                notify(target, plugin.msg("talon-received", "amount", String.valueOf(amount)));
            }

            // ---- /mtitles talonremove <ник> <кол-во>
            case "talonremove" -> {
                if (args.length < 3) {
                    sender.sendMessage(plugin.msg("usage-talonremove"));
                    return true;
                }
                OfflinePlayer target = findPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(plugin.msg("player-not-found", "player", args[1]));
                    return true;
                }
                int amount = parsePositive(args[2]);
                if (amount < 1) {
                    sender.sendMessage(plugin.msg("invalid-number", "value", args[2]));
                    return true;
                }
                int removed = tm.removeTalons(target.getUniqueId(), amount);
                sender.sendMessage(plugin.msg("talon-removed", "player", args[1], "amount", String.valueOf(removed),
                        "balance", String.valueOf(tm.data(target.getUniqueId()).talons)));
                if (removed > 0) notify(target, plugin.msg("talon-lost", "amount", String.valueOf(removed)));
            }

            // ---- /mtitles taloninfo <ник>
            case "taloninfo" -> {
                if (args.length < 2) {
                    sender.sendMessage(plugin.msg("usage-taloninfo"));
                    return true;
                }
                OfflinePlayer target = findPlayer(args[1]);
                if (target == null) {
                    sender.sendMessage(plugin.msg("player-not-found", "player", args[1]));
                    return true;
                }
                sender.sendMessage(plugin.msg("talon-info", "player", args[1],
                        "amount", String.valueOf(tm.data(target.getUniqueId()).talons)));
            }

            default -> help(sender);
        }
        return true;
    }

    private int parsePositive(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private void notify(OfflinePlayer target, Component message) {
        Player online = target.getPlayer();
        if (online != null) online.sendMessage(message);
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String s : SUBS) {
                if (s.equals("menu") || isAdmin(sender)) {
                    if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
                }
            }
            return out;
        }
        if (!isAdmin(sender)) return out;

        String sub = args[0].toLowerCase(Locale.ROOT);
        String cur = args[args.length - 1].toLowerCase(Locale.ROOT);

        boolean playerFirst = List.of("tgive", "ttake", "tgiveall", "tremoveall", "talongive", "talonremove", "taloninfo").contains(sub);
        boolean titleArg = (sub.equals("delete") && args.length == 2)
                || ((sub.equals("tgive") || sub.equals("ttake")) && args.length == 3);

        if (playerFirst && args.length == 2) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(cur)) out.add(p.getName());
            }
        } else if (titleArg) {
            for (String t : plugin.titles().allTitles()) {
                if (t.startsWith(cur)) out.add(t);
            }
        } else if ((sub.equals("talongive") || sub.equals("talonremove")) && args.length == 3) {
            out.addAll(List.of("1", "5", "10"));
        }
        return out;
    }
}
