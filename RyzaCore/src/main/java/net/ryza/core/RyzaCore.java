package net.ryza.core;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class RyzaCore extends JavaPlugin {
    private static RyzaCore inst;
    public static RyzaCore get() { return inst; }

    public Data data;
    public Selector selector;
    public Hud hud;
    public Features features;
    public LobbyWorld lobby;
    public Worlds worlds;
    public Depots depots;
    public Ranks ranks;
    public Kits kits;
    public final Set<UUID> builders = new HashSet<>();

    @Override
    public void onEnable() {
        inst = this;
        saveDefaultConfig();
        data = new Data(this);
        ranks = new Ranks(this);
        kits = new Kits(this);

        selector = new Selector(this);
        getServer().getPluginManager().registerEvents(selector, this);
        features = new Features(this);
        features.start();
        hud = new Hud(this);
        getServer().getPluginManager().registerEvents(hud, this);
        hud.start();
        worlds = new Worlds(this);
        getServer().getPluginManager().registerEvents(worlds, this);
        depots = new Depots(this);
        getServer().getPluginManager().registerEvents(depots, this);
        lobby = new LobbyWorld(this);
        getServer().getPluginManager().registerEvents(lobby, this);

        Commands c = new Commands(this);
        for (String n : List.of("lobi", "oyunlar", "smp", "skyblock", "boxpvp", "towny", "practice", "depo", "sb", "odul", "sc", "bakim", "build", "ryza", "ryu", "rank", "kit")) {
            PluginCommand pc = getCommand(n);
            if (pc != null) { pc.setExecutor(c); pc.setTabCompleter(c); }
            else getLogger().severe("plugin.yml komutu eksik: " + n);
        }

        Bukkit.getScheduler().runTask(this, () -> { worlds.init(); lobby.init(); });
        getLogger().info("RyzaXXL aktif: RyzaCore + ranks/permissions/chat/TAB integration + kits.");
    }

    @Override public void onDisable() {
        if (data != null) data.save();
        if (ranks != null) ranks.shutdown();
    }

    public String modeOf(World w) {
        ConfigurationSection s = getConfig().getConfigurationSection("worlds");
        if (s != null) for (String m : s.getKeys(false)) if (s.getStringList(m).contains(w.getName())) return m;
        return "other";
    }

    public Location spawnOf(String mode) {
        if (mode.equals("lobby")) return (lobby != null && lobby.world != null) ? lobby.spawn() : null;
        List<String> l = getConfig().getStringList("worlds." + mode);
        if (l.isEmpty()) return null;
        World w = Bukkit.getWorld(l.get(0));
        if (w == null) return null;
        Location s = w.getSpawnLocation().add(0.5, 0, 0.5);
        ChunkGenerator g = w.getGenerator();
        if (w.getEnvironment() == World.Environment.NORMAL && !(g instanceof VoidGen)) s.setY(w.getHighestBlockYAt(s) + 1);
        return s;
    }

    public void go(Player p, String mode) {
        String cmd = getConfig().getString("join-commands." + mode, "");
        if (!cmd.isEmpty()) { p.performCommand(cmd); return; }
        Location l = spawnOf(mode);
        if (l != null) p.teleport(l);
        else p.sendMessage(Util.mm(getConfig().getString("prefix", "") + "<red>Bu dunya henuz hazir degil."));
    }

    public boolean toggleBuild(Player p) {
        if (builders.remove(p.getUniqueId())) {
            p.setGameMode(modeOf(p.getWorld()).equals("lobby") ? GameMode.ADVENTURE : GameMode.SURVIVAL);
            return false;
        }
        builders.add(p.getUniqueId()); p.setGameMode(GameMode.CREATIVE); return true;
    }
}