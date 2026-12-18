package net.ryza.core;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.*;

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
        }.runTaskTimer(pl, 20L, 40L);
    }

    public boolean toggleScoreboard(Player player) {
        String key = "hud.scoreboard." + player.getUniqueId();
        boolean enabled = !pl.data.getBoolean(key, true);
        pl.data.set(key, enabled);
        pl.data.save();
        update(player);
        return enabled;
    }

    private boolean scoreboardEnabled(Player p) {
        return pl.data.getBoolean("hud.scoreboard." + p.getUniqueId(), true);
    }

    private String rep(Player p, String s) {
        return s.replace("%player%", p.getName())
                .replace("%online%", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("%ping%", String.valueOf(p.getPing()))
                .replace("%mode%", pl.modeOf(p.getWorld()).toUpperCase(Locale.ROOT))
                .replace("%ip%", pl.getConfig().getString("server-ip", "play.ryzavanilla.com"))
                .replace("%world%", p.getWorld().getName())
                .replace("%kills%", String.valueOf(pl.data.getInt("kills." + p.getUniqueId())))
                .replace("%deaths%", String.valueOf(pl.data.getInt("deaths." + p.getUniqueId())))
                .replace("%streak%", String.valueOf(pl.features.streak(p)));
    }

    private void update(Player p) {
        String mode = pl.modeOf(p.getWorld());
        ConfigurationSection section = pl.getConfig().getConfigurationSection("display." + mode);
        if (section == null) section = pl.getConfig().getConfigurationSection("display.lobby");
        if (section == null) return;

        String header = rep(p, String.join("\n", section.getStringList("tab-header")));
        String footer = rep(p, String.join("\n", section.getStringList("tab-footer")));
        p.sendPlayerListHeaderAndFooter(Util.mm(header), Util.mm(footer));

        if (!scoreboardEnabled(p)) {
            if (p.getScoreboard() == boards.get(p.getUniqueId())) {
                p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            }
            return;
        }

        Scoreboard board = boards.computeIfAbsent(p.getUniqueId(), id -> Bukkit.getScoreboardManager().getNewScoreboard());
        Objective objective = board.getObjective("ryza");
        String title = rep(p, section.getString("title", "RYZAVANILLA"));
        if (objective == null) {
            objective = board.registerNewObjective("ryza", Criteria.DUMMY, Util.mm(title));
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
        } else {
            objective.displayName(Util.mm(title));
        }

        List<String> current = new ArrayList<>();
        List<String> lines = section.getStringList("lines");
        for (int i = 0; i < lines.size() && i < 15; i++) {
            // Her satira benzersiz gizli son ek; ayni metinli satirlar kaybolmaz.
            current.add(Util.legacy(rep(p, lines.get(i))) + "§" + Integer.toHexString(i) + "§r");
        }
        for (String old : last.getOrDefault(p.getUniqueId(), Collections.emptyList())) {
            if (!current.contains(old)) board.resetScores(old);
        }
        int score = current.size();
        for (String line : current) objective.getScore(line).setScore(score--);
        last.put(p.getUniqueId(), current);
        if (p.getScoreboard() != board) p.setScoreboard(board);
    }

    @EventHandler
    public void join(PlayerJoinEvent event) {
        Bukkit.getScheduler().runTaskLater(pl, () -> {
            if (event.getPlayer().isOnline()) update(event.getPlayer());
        }, 2L);
    }

    @EventHandler
    public void quit(PlayerQuitEvent event) {
        boards.remove(event.getPlayer().getUniqueId());
        last.remove(event.getPlayer().getUniqueId());
    }
}
