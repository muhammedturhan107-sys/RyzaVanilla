package net.ryza.core;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.Location;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** BoxPvP (odul + seri), duyuru, bakim modu, gunluk odul, yetkili sohbeti. */
public class Features implements Listener {
    private final RyzaCore pl;
    private final Map<UUID, Integer> streak = new HashMap<>();
    private int announceIndex = 0;

    public Features(RyzaCore pl) { this.pl = pl; }

    public int streak(Player p) { return streak.getOrDefault(p.getUniqueId(), 0); }
    private FileConfiguration cfg() { return pl.getConfig(); }
    private String prefix() { return cfg().getString("prefix", ""); }

    public void start() {
        pl.getServer().getPluginManager().registerEvents(this, pl);
        long sec = Math.max(30, cfg().getLong("announcer.interval-seconds", 180));
        Bukkit.getScheduler().runTaskTimer(pl, () -> {
            if (!cfg().getBoolean("announcer.enabled", true)) return;
            var msgs = cfg().getStringList("announcer.messages");
            if (msgs.isEmpty()) return;
            String m = msgs.get(announceIndex++ % msgs.size());
            Bukkit.broadcast(Util.mm(prefix() + m.replace("%ip%", cfg().getString("server-ip", ""))));
        }, sec * 20L, sec * 20L);
    }

    @EventHandler
    public void death(PlayerDeathEvent e) {
        Player v = e.getPlayer();
        if (!pl.modeOf(v.getWorld()).equals("boxpvp")) return;
        Player k = v.getKiller();
        if (cfg().getBoolean("boxpvp.keep-inventory", true)) {
            e.setKeepInventory(true);
            e.getDrops().clear();
            e.setKeepLevel(true);
            e.setDroppedExp(0);
        }
        streak.remove(v.getUniqueId());
        pl.data.add("deaths." + v.getUniqueId(), 1);
        if (k != null && !k.equals(v)) {
            int s = streak.merge(k.getUniqueId(), 1, Integer::sum);
            pl.data.add("kills." + k.getUniqueId(), 1);
            for (String c : cfg().getStringList("boxpvp.kill-reward-commands")) {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replace("%player%", k.getName()));
            }
            int every = Math.max(1, cfg().getInt("boxpvp.streak-broadcast-every", 5));
            if (s % every == 0) {
                Bukkit.broadcast(Util.mm(prefix() + "<red>" + k.getName() + " <gray>tam <yellow>" + s + " <gray>kişilik öldürme serisine ulaştı!"));
                for (String c : cfg().getStringList("boxpvp.streak-reward-commands")) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replace("%player%", k.getName()).replace("%streak%", String.valueOf(s)));
                }
            }
        }
        pl.data.save();
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (v.isOnline() && v.isDead()) v.spigot().respawn();
        }, 2L);
    }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (cfg().getBoolean("maintenance.enabled", false) && !p.hasPermission("ryza.bakim.bypass")) {
            Bukkit.getScheduler().runTask(pl, () -> p.kick(Util.mm(cfg().getString("maintenance.kick-message", "<red>Sunucu bakımda."))));
        }
    }

    @EventHandler
    public void respawn(PlayerRespawnEvent e) {
        if (e.isBedSpawn() || e.isAnchorSpawn()) return;
        String m = pl.modeOf(e.getPlayer().getWorld());
        if (m.equals("other") || m.equals("skyblock")) return;
        Location l = pl.spawnOf(m);
        if (l != null) e.setRespawnLocation(l);
    }

    public void daily(Player p) {
        long cd = cfg().getLong("daily.cooldown-hours", 24) * 3600000L;
        long last = pl.data.getLong("daily." + p.getUniqueId());
        long left = last + cd - System.currentTimeMillis();
        if (left > 0) {
            long h = left / 3600000L, m = (left / 60000L) % 60;
            p.sendMessage(Util.mm(prefix() + "<red>Günlük ödülünü zaten aldın. Kalan süre: <yellow>" + h + "sa " + m + "dk"));
            return;
        }
        for (String c : cfg().getStringList("daily.commands")) {
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), c.replace("%player%", p.getName()));
        }
        pl.data.set("daily." + p.getUniqueId(), System.currentTimeMillis());
        pl.data.save();
        p.sendMessage(Util.mm(prefix() + "<green>Günlük ödülünü aldın!"));
    }

    public void staff(CommandSender from, String msg) {
        String name = from.getName();
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.hasPermission("ryza.staffchat")) p.sendMessage(Util.mm("<dark_gray>[<red>Yetkili<dark_gray>] <white>" + name + "<dark_gray>: <aqua>") .append(net.kyori.adventure.text.Component.text(msg)));
        }
    }
}
