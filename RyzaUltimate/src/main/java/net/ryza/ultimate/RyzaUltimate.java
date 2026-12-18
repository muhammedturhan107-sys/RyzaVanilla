package net.ryza.ultimate;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import java.util.*;

public final class RyzaUltimate extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {
    private final MiniMessage mini = MiniMessage.miniMessage();
    private final Map<UUID, PermissionAttachment> attachments = new HashMap<>();
    private Scoreboard scoreboard;

    @Override public void onEnable() {
        saveDefaultConfig();
        scoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
        for (String name : List.of("ryu", "rank", "kit")) {
            PluginCommand command = getCommand(name);
            if (command != null) { command.setExecutor(this); command.setTabCompleter(this); }
        }
        Bukkit.getPluginManager().registerEvents(this, this);
        for (Player player : Bukkit.getOnlinePlayers()) applyRank(player);
        long period = Math.max(20L, getConfig().getLong("settings.refresh-ticks", 40L));
        Bukkit.getScheduler().runTaskTimer(this, this::refreshAll, 1L, period);
        getLogger().info("RyzaUltimate rank/chat/TAB foundation enabled.");
    }

    @Override public void onDisable() {
        for (PermissionAttachment attachment : attachments.values()) attachment.remove();
        attachments.clear();
    }

    private String rank(Player player) {
        return getConfig().getString("users." + player.getUniqueId(), "Oyuncu");
    }

    private ConfigurationSection rankSection(String rank) {
        ConfigurationSection section = getConfig().getConfigurationSection("ranks." + rank);
        if (section == null) section = getConfig().getConfigurationSection("ranks.Oyuncu");
        return section;
    }

    private String prefix(Player player) {
        ConfigurationSection section = rankSection(rank(player));
        return section == null ? "" : section.getString("prefix", "");
    }

    private String replace(String input, Player player) {
        return input.replace("%player%", player.getName())
            .replace("%rank%", rank(player)).replace("%prefix%", prefix(player))
            .replace("%online%", Integer.toString(Bukkit.getOnlinePlayers().size()))
            .replace("%max_online%", Integer.toString(Bukkit.getMaxPlayers()))
            .replace("%ping%", Integer.toString(player.getPing()));
    }

    private Component parse(String input, Player player) {
        return mini.deserialize(replace(input, player));
    }

    private void applyRank(Player player) {
        PermissionAttachment old = attachments.remove(player.getUniqueId());
        if (old != null) old.remove();
        PermissionAttachment attachment = player.addAttachment(this);
        attachments.put(player.getUniqueId(), attachment);
        ConfigurationSection section = rankSection(rank(player));
        if (section != null) {
            for (String permission : section.getStringList("permissions")) {
                if (permission.equals("*")) {
                    attachment.setPermission("ryza.admin", true);
                    attachment.setPermission("ryza.rank", true);
                    attachment.setPermission("ryza.kit.admin", true);
                } else attachment.setPermission(permission, true);
            }
        }
        refreshPlayer(player);
    }

    private Component lines(List<String> values, Player player) {
        Component result = Component.empty();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) result = result.append(Component.newline());
            result = result.append(parse(values.get(i), player));
        }
        return result;
    }

    private void refreshAll() {
        for (Player player : Bukkit.getOnlinePlayers()) refreshPlayer(player);
    }

    private void refreshPlayer(Player player) {
        if (getConfig().getBoolean("settings.tab-enabled", true)) {
            player.sendPlayerListHeaderAndFooter(
                lines(getConfig().getStringList("settings.tab-header"), player),
                lines(getConfig().getStringList("settings.tab-footer"), player)
            );
            player.playerListName(parse(prefix(player) + "<white>" + player.getName(), player));
        }
        if (getConfig().getBoolean("settings.nametag-enabled", true)) {
            String safe = rank(player).replaceAll("[^A-Za-z0-9_]", "_");
            String teamName = "ryza_" + safe;
            if (teamName.length() > 16) teamName = teamName.substring(0, 16);
            Team team = scoreboard.getTeam(teamName);
            if (team == null) team = scoreboard.registerNewTeam(teamName);
            team.prefix(mini.deserialize(prefix(player)));
            team.addEntry(player.getName());
            if (player.getScoreboard() != scoreboard) player.setScoreboard(scoreboard);
        }
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) { applyRank(event.getPlayer()); }

    @EventHandler public void onQuit(PlayerQuitEvent event) {
        PermissionAttachment attachment = attachments.remove(event.getPlayer().getUniqueId());
        if (attachment != null) attachment.remove();
    }

    @EventHandler public void onChat(AsyncChatEvent event) {
        if (!getConfig().getBoolean("settings.chat-enabled", true)) return;
        Player player = event.getPlayer();
        String format = getConfig().getString("settings.chat-format",
            "%prefix%<white>%player% <dark_gray>» <gray>%message%");
        String[] parts = format.split("%message%", 2);
        Component before = parse(parts[0], player);
        Component after = parts.length > 1 ? parse(parts[1], player) : Component.empty();
        event.renderer((source, displayName, message, viewer) ->
            before.append(message).append(after));
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("rank")) {
            if (args.length == 0) {
                if (sender instanceof Player player) sender.sendMessage(mini.deserialize("<gray>Rütben: <white>" + rank(player)));
                else sender.sendMessage("Bu komut oyuncu gerektirir.");
                return true;
            }
            if (!sender.hasPermission("ryza.rank")) { sender.sendMessage("Yetkin yok."); return true; }
            if (args.length != 2) { sender.sendMessage("/rank <oyuncu> <grup>"); return true; }
            Player target = Bukkit.getPlayerExact(args[0]);
            if (target == null || !getConfig().isConfigurationSection("ranks." + args[1])) {
                sender.sendMessage("Oyuncu çevrimiçi değil veya grup bulunamadı."); return true;
            }
            getConfig().set("users." + target.getUniqueId(), args[1]);
            saveConfig();
            applyRank(target);
            sender.sendMessage("Rütbe güncellendi: " + target.getName() + " -> " + args[1]);
            return true;
        }
        if (command.getName().equalsIgnoreCase("kit")) {
            sender.sendMessage("Kit modülü henüz eklenmedi; sonraki geliştirme aşamasında.");
            return true;
        }
        if (command.getName().equalsIgnoreCase("ryu")) {
            if (!sender.hasPermission("ryza.admin")) { sender.sendMessage("Yetkin yok."); return true; }
            if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
                reloadConfig(); refreshAll(); sender.sendMessage("RyzaUltimate ayarları yenilendi.");
            } else sender.sendMessage("/ryu reload | /rank <oyuncu> <grup>");
            return true;
        }
        return true;
    }

    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (command.getName().equalsIgnoreCase("rank") && args.length == 2) {
            ConfigurationSection section = getConfig().getConfigurationSection("ranks");
            if (section == null) return List.of();
            return section.getKeys(false).stream()
                .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT)))
                .sorted().toList();
        }
        if (command.getName().equalsIgnoreCase("ryu") && args.length == 1) return List.of("reload");
        return List.of();
    }
}