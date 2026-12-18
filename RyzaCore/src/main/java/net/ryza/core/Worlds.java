package net.ryza.core;

import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/** Mod dunyalarini olusturur ve modlar arasi envanteri ayirir (her mod kendi envanteri). */
public class Worlds implements Listener {
    private final RyzaCore pl;
    private final File dir;

    public Worlds(RyzaCore pl) {
        this.pl = pl;
        this.dir = new File(pl.getDataFolder(), "inventories");
        dir.mkdirs();
    }

    // ---------- dunyalar ----------
    public void init() {
        if (!pl.getConfig().getBoolean("create-worlds", true)) return;
        for (String m : List.of("smp", "towny")) {
            List<String> n = pl.getConfig().getStringList("worlds." + m);
            if (n.size() > 0) make(n.get(0), World.Environment.NORMAL, false);
            if (n.size() > 1) make(n.get(1), World.Environment.NETHER, false);
            if (n.size() > 2) make(n.get(2), World.Environment.THE_END, false);
        }
        for (String m : List.of("boxpvp", "practice")) {
            List<String> n = pl.getConfig().getStringList("worlds." + m);
            if (n.isEmpty()) continue;
            World w = make(n.get(0), World.Environment.NORMAL, true);
            if (w == null) continue;
            w.setSpawnLocation(0, 65, 0);
            if (w.getBlockAt(0, 64, 0).getType().isAir()) {
                if (m.equals("boxpvp")) buildBox(w); else buildPractice(w);
            }
        }
    }

    private World make(String name, World.Environment env, boolean voidGen) {
        World w = Bukkit.getWorld(name);
        if (w != null) return w;
        WorldCreator wc = new WorldCreator(name).environment(env);
        if (voidGen) { wc.generator(new VoidGen()); wc.generateStructures(false); }
        return wc.createWorld();
    }

    private void buildBox(World w) {
        int H = 20;
        for (int x = -H; x <= H; x++) {
            for (int z = -H; z <= H; z++) {
                w.getBlockAt(x, 63, z).setType(Material.BEDROCK, false);
                w.getBlockAt(x, 64, z).setType(((x + z) & 1) == 0 ? Material.POLISHED_DEEPSLATE : Material.DEEPSLATE_TILES, false);
            }
        }
        for (int i = -H; i <= H; i++) {
            for (int y = 65; y <= 70; y++) {
                w.getBlockAt(H, y, i).setType(Material.DEEPSLATE_BRICKS, false);
                w.getBlockAt(-H, y, i).setType(Material.DEEPSLATE_BRICKS, false);
                w.getBlockAt(i, y, H).setType(Material.DEEPSLATE_BRICKS, false);
                w.getBlockAt(i, y, -H).setType(Material.DEEPSLATE_BRICKS, false);
            }
            if (Math.floorMod(i, 4) == 0) {
                w.getBlockAt(H, 71, i).setType(Material.SEA_LANTERN, false);
                w.getBlockAt(-H, 71, i).setType(Material.SEA_LANTERN, false);
                w.getBlockAt(i, 71, H).setType(Material.SEA_LANTERN, false);
                w.getBlockAt(i, 71, -H).setType(Material.SEA_LANTERN, false);
            }
        }
        for (int sx : new int[]{-8, 8}) for (int sz : new int[]{-8, 8})
            for (int y = 65; y <= 68; y++) w.getBlockAt(sx, y, sz).setType(Material.QUARTZ_PILLAR, false);
        text(w, 0.5, 69, 0.5, "<red><bold>BOXPVP</bold>\n<gray>Son kalan kazanır!", 2.5f);
    }

    private void buildPractice(World w) {
        int R = 20;
        for (int x = -R; x <= R; x++) {
            for (int z = -R; z <= R; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > R + 0.5) continue;
                w.getBlockAt(x, 63, z).setType(Material.DEEPSLATE_BRICKS, false);
                w.getBlockAt(x, 64, z).setType(d > R - 1.5 ? Material.SMOOTH_QUARTZ : Material.POLISHED_ANDESITE, false);
            }
        }
        text(w, 0.5, 68, 0.5, "<light_purple><bold>PRACTICE</bold>\n<gray>Düello ve ELO sıralaması", 2.5f);
    }

    private void text(World w, double x, double y, double z, String mini, float scale) {
        w.spawn(new Location(w, x, y, z), TextDisplay.class, d -> {
            d.text(Util.mm(mini));
            d.setBillboard(Display.Billboard.CENTER);
            d.setShadowed(true);
            d.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
            d.setTransformation(new Transformation(new Vector3f(0, 0, 0), new AxisAngle4f(0, 0, 0, 1), new Vector3f(scale, scale, scale), new AxisAngle4f(0, 0, 0, 1)));
        });
    }

    // ---------- korumalar ----------
    private boolean prot(Player p) {
        if (pl.builders.contains(p.getUniqueId())) return false;
        return pl.getConfig().getStringList("protected-modes").contains(pl.modeOf(p.getWorld()));
    }
    @EventHandler public void brk(BlockBreakEvent e) { if (prot(e.getPlayer())) e.setCancelled(true); }
    @EventHandler public void put(BlockPlaceEvent e) { if (prot(e.getPlayer())) e.setCancelled(true); }

    // ---------- mod basina envanter ----------
    @EventHandler
    public void changed(PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        String from = pl.modeOf(e.getFrom());
        String to = pl.modeOf(p.getWorld());
        if (from.equals(to)) return;
        pl.builders.remove(p.getUniqueId());
        if (!from.equals("lobby")) save(p, from);
        if (to.equals("lobby")) lobbyKit(p); else load(p, to);
    }

    public void lobbyKit(Player p) {
        pl.builders.remove(p.getUniqueId());
        reset(p);
        p.setGameMode(GameMode.ADVENTURE);
        p.getInventory().setItem(4, pl.selector.item());
        p.getInventory().setHeldItemSlot(4);
    }

    private void reset(Player p) {
        p.getInventory().clear();
        p.getEnderChest().clear();
        p.setHealth(20);
        p.setFoodLevel(20);
        p.setSaturation(20f);
        p.setExp(0);
        p.setLevel(0);
        p.setFireTicks(0);
        for (PotionEffect ef : p.getActivePotionEffects()) p.removePotionEffect(ef.getType());
    }

    private File file(Player p) { return new File(dir, p.getUniqueId() + ".yml"); }

    private void save(Player p, String mode) {
        File f = file(p);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        y.set(mode + ".storage", Arrays.asList(p.getInventory().getStorageContents()));
        y.set(mode + ".armor", Arrays.asList(p.getInventory().getArmorContents()));
        y.set(mode + ".offhand", p.getInventory().getItemInOffHand());
        y.set(mode + ".ender", Arrays.asList(p.getEnderChest().getContents()));
        y.set(mode + ".health", p.getHealth());
        y.set(mode + ".food", p.getFoodLevel());
        y.set(mode + ".saturation", p.getSaturation());
        y.set(mode + ".exp", (double) p.getExp());
        y.set(mode + ".level", p.getLevel());
        try {
            y.save(f);
        } catch (IOException ex) {
            pl.getLogger().severe("Envanter kaydedilemedi: " + p.getName() + " / " + mode);
            ex.printStackTrace();
        }
    }

    private ItemStack[] toArr(List<?> l, int size) {
        ItemStack[] a = new ItemStack[size];
        if (l == null) return a;
        for (int i = 0; i < l.size() && i < size; i++) if (l.get(i) instanceof ItemStack s) a[i] = s;
        return a;
    }

    private void load(Player p, String mode) {
        File f = file(p);
        YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
        reset(p);
        p.setGameMode(GameMode.SURVIVAL);
        if (!y.contains(mode)) return;

        if (y.contains(mode + ".storage")) {
            p.getInventory().setStorageContents(
                toArr(y.getList(mode + ".storage"), p.getInventory().getStorageContents().length)
            );
        } else if (y.contains(mode + ".contents")) {
            // Eski kayıtlarla geriye dönük uyumluluk
            p.getInventory().setContents(
                toArr(y.getList(mode + ".contents"), p.getInventory().getContents().length)
            );
        }

        if (y.contains(mode + ".armor")) {
            p.getInventory().setArmorContents(
                toArr(y.getList(mode + ".armor"), p.getInventory().getArmorContents().length)
            );
        }
        if (y.contains(mode + ".offhand")) {
            p.getInventory().setItemInOffHand(y.getItemStack(mode + ".offhand"));
        }

        p.getEnderChest().setContents(
            toArr(y.getList(mode + ".ender"), p.getEnderChest().getSize())
        );
        p.setHealth(Math.max(1, Math.min(20, y.getDouble(mode + ".health", 20))));
        p.setFoodLevel(Math.max(0, Math.min(20, y.getInt(mode + ".food", 20))));
        p.setSaturation(Math.max(0, Math.min(20, (float) y.getDouble(mode + ".saturation", 20))));
        p.setExp(Math.max(0, Math.min(1, (float) y.getDouble(mode + ".exp", 0))));
        p.setLevel(Math.max(0, y.getInt(mode + ".level", 0)));
    }
}
