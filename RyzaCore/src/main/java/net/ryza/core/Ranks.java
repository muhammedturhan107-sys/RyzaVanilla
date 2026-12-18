package net.ryza.core;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.configuration.ConfigurationSection;
import java.util.*;

public final class Ranks implements Listener {
    private final RyzaCore plugin;
    private final MiniMessage mini = MiniMessage.miniMessage();
    private final Map<UUID, PermissionAttachment> attachments = new HashMap<>();

    public Ranks(RyzaCore plugin) {
        this.plugin = plugin;
        Bukkit.getPluginManager().registerEvents(this, plugin);
        for (Player p : Bukkit.getOnlinePlayers()) apply(p);
    }

    public String rank(Player p) { return plugin.getConfig().getString("users." + p.getUniqueId(), "Oyuncu"); }
    public boolean hasRank(String name) { return plugin.getConfig().isConfigurationSection("ranks." + name); }
    public List<String> rankNames() {
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("ranks");
        return s == null ? List.of() : s.getKeys(false).stream().sorted().toList();
    }
    private ConfigurationSection section(Player p) {
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("ranks." + rank(p));
        return s == null ? plugin.getConfig().getConfigurationSection("ranks.Oyuncu") : s;
    }
    public String prefix(Player p) { ConfigurationSection s = section(p); return s == null ? "" : s.getString("prefix", ""); }

    public String replace(String input, Player p) {
        return input.replace("%player%", p.getName())
            .replace("%rank%", rank(p)).replace("%prefix%", prefix(p))
            .replace("%online%", Integer.toString(Bukkit.getOnlinePlayers().size()))
            .replace("%max_online%", Integer.toString(Bukkit.getMaxPlayers()))
            .replace("%ping%", Integer.toString(p.getPing()));
    }
    private Component parse(String input, Player p) { return mini.deserialize(replace(input, p)); }
    public Component playerListName(Player p) { return parse(prefix(p) + "<white>" + p.getName(), p); }

    private void apply(Player p) {
        PermissionAttachment old = attachments.remove(p.getUniqueId());
        if (old != null) old.remove();
        PermissionAttachment attachment = p.addAttachment(plugin);
        attachments.put(p.getUniqueId(), attachment);
        ConfigurationSection s = section(p);
        if (s != null) for (String permission : s.getStringList("permissions")) {
            if (permission.equals("*")) {
                attachment.setPermission("ryza.admin", true);
                attachment.setPermission("ryza.rank", true);
                attachment.setPermission("ryza.kit.admin", true);
                attachment.setPermission("ryza.build", true);
                attachment.setPermission("ryza.staffchat", true);
                attachment.setPermission("ryza.bakim.bypass", true);
            } else attachment.setPermission(permission, true);
        }
        p.playerListName(playerListName(p));
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (viewer.getScoreboard() != null) applyToBoard(viewer.getScoreboard());
        }
        applyToBoard(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    public void applyToBoard(Scoreboard board) {
        for (Player target : Bukkit.getOnlinePlayers()) {
            String teamName = "rx" + target.getUniqueId().toString().replace("-", "").substring(0, 14);
            Team team = board.getTeam(teamName);
            if (team == null) team = board.registerNewTeam(teamName);
            team.prefix(mini.deserialize(prefix(target)));
            team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
            if (!team.hasEntry(target.getName())) team.addEntry(target.getName());
        }
    }

    public void setRank(Player target, String rank) {
        plugin.getConfig().set("users." + target.getUniqueId(), rank);
        plugin.saveConfig();
        apply(target);
    }

    public void reload() {
        for (Player p : Bukkit.getOnlinePlayers()) apply(p);
    }
    public void shutdown() {
        for (PermissionAttachment a : attachments.values()) a.remove();
        attachments.clear();
    }

    @EventHandler public void join(PlayerJoinEvent e) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (e.getPlayer().isOnline()) apply(e.getPlayer());
        });
    }
    @EventHandler public void quit(PlayerQuitEvent e) {
        PermissionAttachment a = attachments.remove(e.getPlayer().getUniqueId());
        if (a != null) a.remove();
    }
    @EventHandler public void chat(AsyncChatEvent e) {
        if (!plugin.getConfig().getBoolean("ranks-settings.chat-enabled", true)) return;
        Player p = e.getPlayer();
        String format = plugin.getConfig().getString("ranks-settings.chat-format",
            "%prefix%<white>%player% <dark_gray>» <gray>%message%");
        String[] parts = format.split("%message%", 2);
        Component before = parse(parts[0], p);
        Component after = parts.length > 1 ? parse(parts[1], p) : Component.empty();
        e.renderer((source, displayName, message, viewer) -> before.append(message).append(after));
    }
}