package net.ryza.core;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

/** Oyuncu + oyun modu bazinda kalici, birbirinden bagimsiz depo. */
public final class Depots implements Listener {
    private final RyzaCore plugin;
    private final File folder;

    private static final class Holder implements InventoryHolder {
        private final String mode;
        private Inventory inventory;
        private Holder(String mode) { this.mode = mode; }
        @Override public Inventory getInventory() { return inventory; }
    }

    public Depots(RyzaCore plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "depots");
        if (!folder.exists() && !folder.mkdirs()) {
            plugin.getLogger().warning("Depo klasoru olusturulamadi: " + folder.getPath());
        }
    }

    public void open(Player player) {
        String mode = plugin.modeOf(player.getWorld());
        if (mode.equals("other") || mode.equals("lobby")) {
            player.sendMessage(Util.mm(plugin.getConfig().getString("prefix", "") + "<red>Depoyu kullanmak icin bir oyun modunda olmalisin."));
            return;
        }
        Holder holder = new Holder(mode);
        String title = plugin.getConfig().getString("depot-titles." + mode, "<dark_green>" + mode.toUpperCase() + " DEPO");
        holder.inventory = Bukkit.createInventory(holder, 54, Util.mm(title));
        File file = file(player.getUniqueId());
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        holder.inventory.setContents(yaml.getList(mode, java.util.List.of()).toArray(new org.bukkit.inventory.ItemStack[0]));
        player.openInventory(holder.inventory);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof Holder holder)) return;
        save((Player) event.getPlayer(), holder.mode, event.getInventory());
    }

    private File file(UUID uuid) { return new File(folder, uuid + ".yml"); }

    private void save(Player player, String mode, Inventory inventory) {
        File file = file(player.getUniqueId());
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        yaml.set(mode, inventory.getContents());
        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("Depo kaydedilemedi: " + player.getName() + " / " + mode);
            ex.printStackTrace();
        }
    }
}
