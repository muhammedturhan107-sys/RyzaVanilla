package net.ryza.core;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import java.util.*;

/** Ayri lobi dunyasi: bos dunya uretir, yuzen ada + 5 oyun pad'i + 3D (display) yazilar kurar. */
public class LobbyWorld implements Listener {
    static final int Y = 100;   // zemin yuksekligi
    static final int R = 26;    // ada yaricapi
    static final int PR = 16;   // pad mesafesi

    private final RyzaCore pl;
    public World world;
    private final List<int[]> pads = new ArrayList<>();
    private final Map<UUID, Long> cooldown = new HashMap<>();

    public LobbyWorld(RyzaCore pl) { this.pl = pl; }

    public Location spawn() { return new Location(world, 0.5, Y + 1, 0.5, 0f, 0f); }

    public void init() {
        WorldCreator wc = new WorldCreator(pl.getConfig().getStringList("worlds.lobby").isEmpty() ? "lobi" : pl.getConfig().getStringList("worlds.lobby").get(0));
        wc.generator(new VoidGen());
        wc.generateStructures(false);
        world = wc.createWorld();
        if (world == null) { pl.getLogger().severe("Lobi dunyasi olusturulamadi!"); return; }
        world.setSpawnLocation(0, Y + 1, 0);
        computePads();
        if (world.getBlockAt(0, Y, 0).getType().isAir()) build();
        Bukkit.getScheduler().runTaskTimer(pl, () -> { world.setTime(6000); world.setStorm(false); world.setThundering(false); }, 20L, 200L);
    }

    private void computePads() {
        pads.clear();
        for (int i = 0; i < Modes.ALL.size(); i++) {
            double a = Math.toRadians(i * 72 - 90);
            pads.add(new int[]{(int) Math.round(PR * Math.cos(a)), (int) Math.round(PR * Math.sin(a))});
        }
    }

    public void build() {
        computePads();
        for (Entity e : world.getEntities()) if (e.getScoreboardTags().contains("ryza_lobby")) e.remove();

        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > R + 0.5) continue;
                Material top;
                if (d > R - 1.5) top = Material.SMOOTH_QUARTZ;
                else if (d < 4.5) top = ((x + z) % 2 == 0) ? Material.POLISHED_BLACKSTONE : Material.POLISHED_BLACKSTONE_BRICKS;
                else top = ((Math.abs(x) + Math.abs(z)) % 8 == 0) ? Material.STONE_BRICKS : Material.POLISHED_ANDESITE;
                world.getBlockAt(x, Y, z).setType(top, false);
                world.getBlockAt(x, Y - 1, z).setType(Material.DEEPSLATE_BRICKS, false);
                // alt koni (yuzen ada gorunumu)
                for (int k = 1; k <= 9; k++) {
                    if (d <= R - 3 * k * 0.9) world.getBlockAt(x, Y - 1 - k, z).setType(Material.DEEPSLATE, false);
                }
                // kenar korkuluk
                if (d > R - 1.5) {
                    world.getBlockAt(x, Y + 1, z).setType(Math.floorMod(x + z, 6) == 0 ? Material.SEA_LANTERN : Material.QUARTZ_SLAB, false);
                }
            }
        }

        for (int i = 0; i < Modes.ALL.size(); i++) {
            Modes.Mode m = Modes.ALL.get(i);
            int[] c = pads.get(i);
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    boolean border = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    world.getBlockAt(c[0] + dx, Y, c[1] + dz).setType(border ? m.pad() : Material.WHITE_CONCRETE, false);
                }
            }
            text(c[0] + 0.5, Y + 4.2, c[1] + 0.5, m.color() + "<bold>" + m.name() + "</bold>\n<gray>" + m.desc() + "\n<yellow>▶ Pad'e bas ◀", 1.4f);
            ItemDisplay idp = world.spawn(new Location(world, c[0] + 0.5, Y + 2.3, c[1] + 0.5), ItemDisplay.class, d -> {
                d.setItemStack(new ItemStack(m.icon()));
                d.setBillboard(Display.Billboard.VERTICAL);
                d.setTransformation(new Transformation(new Vector3f(0, 0, 0), new AxisAngle4f(0, 0, 0, 1), new Vector3f(1.6f, 1.6f, 1.6f), new AxisAngle4f(0, 0, 0, 1)));
                d.addScoreboardTag("ryza_lobby");
            });
        }
        text(0.5, Y + 6.5, 0.5, "<gradient:#ff4d6d:#ffb86b><bold>RYZAVANILLA</bold></gradient>\n<gray>Bir oyun seç ve macerana başla!", 3.2f);
        pl.getLogger().info("Lobi kuruldu.");
    }

    private void text(double x, double y, double z, String mini, float scale) {
        world.spawn(new Location(world, x, y, z), TextDisplay.class, d -> {
            d.text(Util.mm(mini));
            d.setBillboard(Display.Billboard.CENTER);
            d.setShadowed(true);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            d.setViewRange(2.0f);
            d.setTransformation(new Transformation(new Vector3f(0, 0, 0), new AxisAngle4f(0, 0, 0, 1), new Vector3f(scale, scale, scale), new AxisAngle4f(0, 0, 0, 1)));
            d.addScoreboardTag("ryza_lobby");
        });
    }

    private boolean inLobby(Entity e) { return world != null && e.getWorld().equals(world); }
    private boolean canBuild(Player p) { return pl.builders.contains(p.getUniqueId()); }

    @EventHandler
    public void join(PlayerJoinEvent e) {
        e.joinMessage(null);
        if (world == null) return;
        Player p = e.getPlayer();
        if (p.getWorld().equals(world)) pl.worlds.lobbyKit(p);
        else p.teleport(spawn());
        p.sendMessage(Util.mm(pl.getConfig().getString("prefix", "") + "<white>RyzaVanilla'ya hoş geldin! <gray>Pusula ile ya da pad'lere basarak oyun seç."));
    }

    @EventHandler
    public void quit(PlayerQuitEvent e) {
        e.quitMessage(null);
        pl.builders.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void move(PlayerMoveEvent e) {
        if (world == null) return;
        Location t = e.getTo();
        if (!t.getWorld().equals(world)) return;
        Player p = e.getPlayer();
        if (t.getY() < Y - 25) { p.teleport(spawn()); return; }
        Location f = e.getFrom();
        if (f.getBlockX() == t.getBlockX() && f.getBlockZ() == t.getBlockZ() && f.getBlockY() == t.getBlockY()) return;
        for (int i = 0; i < pads.size(); i++) {
            int[] c = pads.get(i);
            if (Math.abs(t.getBlockX() - c[0]) <= 2 && Math.abs(t.getBlockZ() - c[1]) <= 2 && t.getY() < Y + 3) {
                long now = System.currentTimeMillis();
                if (now - cooldown.getOrDefault(p.getUniqueId(), 0L) < 4000) return;
                cooldown.put(p.getUniqueId(), now);
                pl.selector.go(p, Modes.ALL.get(i));
                return;
            }
        }
    }

    @EventHandler public void damage(EntityDamageEvent e) { if (e.getEntity() instanceof Player && inLobby(e.getEntity())) e.setCancelled(true); }
    @EventHandler public void food(FoodLevelChangeEvent e) { if (inLobby(e.getEntity())) e.setCancelled(true); }
    @EventHandler public void weather(WeatherChangeEvent e) { if (world != null && e.getWorld().equals(world) && e.toWeatherState()) e.setCancelled(true); }
    @EventHandler public void spawnMob(CreatureSpawnEvent e) { if (inLobby(e.getEntity()) && e.getSpawnReason() != CreatureSpawnEvent.SpawnReason.CUSTOM) e.setCancelled(true); }
    @EventHandler public void brk(BlockBreakEvent e) { if (inLobby(e.getPlayer()) && !canBuild(e.getPlayer())) e.setCancelled(true); }
    @EventHandler public void place(BlockPlaceEvent e) { if (inLobby(e.getPlayer()) && !canBuild(e.getPlayer())) e.setCancelled(true); }
    @EventHandler public void drop(PlayerDropItemEvent e) { if (inLobby(e.getPlayer()) && !canBuild(e.getPlayer())) e.setCancelled(true); }
    @EventHandler public void swap(PlayerSwapHandItemsEvent e) { if (inLobby(e.getPlayer()) && !canBuild(e.getPlayer())) e.setCancelled(true); }
    @EventHandler public void inv(InventoryClickEvent e) {
        if (e.getWhoClicked() instanceof Player p && inLobby(p) && !canBuild(p)) e.setCancelled(true);
    }
    @EventHandler public void phys(PlayerInteractEvent e) {
        if (e.getAction() == Action.PHYSICAL && inLobby(e.getPlayer())) e.setCancelled(true);
    }
}
