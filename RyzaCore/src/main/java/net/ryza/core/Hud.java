package net.ryza.core;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import java.util.*;

/** Her moda ozel tab listesi (header/footer) ve scoreboard. */
public class Hud implements Listener {
    private final RyzaCore pl;
    private final Map<UUID, Scoreboard> boards = new HashMap<>();
    private final Map<UUID, List<String>> last = new HashMap<>();

    public Hud(RyzaCore pl) { this.pl = pl; }

    public void start() {
        new BukkitRunnable() {
            @Override public void run() {
                for (Player p : Bukkit.getOnlinePlayers()) update(p);
            }
        }.runTaskTimer(pl, 20L, 20L);
    }

    private String rep(Player p, String s) {
        return s.replace("%player%", p.getName())
                .replace("%online%", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("%ping%", String.valueOf(p.getPing()))
                .replace("%mode%", pl.modeOf(p.getWorld()).toUpperCase())
                .replace("%ip%", pl.getConfig().getString("server-ip", "play.ryzavanilla.com"))
                .replace("%world%", p.getWorld().getName())
                .replace("%kills%", String.valueOf(pl.data.getInt("kills." + p.getUniqueId())))
                .replace("%deaths%", String.valueOf(pl.data.getInt("deaths." + p.getUniqueId())))
                .replace("%streak%", String.valueOf(pl.features.streak(p)));
    }

    private void update(Player p) {
        ConfigurationSection s = pl.getConfig().getConfigurationSection("display." + pl.modeOf(p.getWorld()));
        if (s == null) s = pl.getConfig().getConfigurationSection("display.lobby");
        if (s == null) return;

        String header = rep(p, String.join("\n", s.getStringList("tab-header")));
        String footer = rep(p, String.join("\n", s.getStringList("tab-footer")));
        p.sendPlayerListHeaderAndFooter(Util.mm(header), Util.mm(footer));

        Scoreboard b = boards.computeIfAbsent(p.getUniqueId(), k -> Bukkit.getScoreboardManager().getNewScoreboard());
        Objective o = b.getObjective("ryza");
        Objects.requireNonNull(s);
        if (o == null) {
            o = b.registerNewObjective("ryza", Criteria.DUMMY, Util.mm(rep(p, s.getString("title", "RYZA"))));
            o.setDisplaySlot(DisplaySlot.SIDEBAR);
        } else {
            o.displayName(Util.mm(rep(p, s.getString("title", "RYZA"))));
        }

        List<String> lines = s.getStringList("lines");
        List<String> now = new ArrayList<>();
        for (int i = 0; i < lines.size() && i < 15; i++) {
            now.add(Util.legacy(rep(p, lines.get(i))) + "§" + Integer.toHexString(i) + "§r");
        }
        for (String old : last.getOrDefault(p.getUniqueId(), List.of())) {
            if (!now.contains(old)) b.resetScores(old);
        }
        int score = now.size();
        for (String l : now) o.getScore(l).setScore(score--);
        last.put(p.getUniqueId(), now);
        if (p.getScoreboard() != b) p.setScoreboard(b);
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        boards.remove(e.getPlayer().getUniqueId());
        last.remove(e.getPlayer().getUniqueId());
    }
}
