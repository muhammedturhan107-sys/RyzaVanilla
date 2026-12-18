package net.ryza.core;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.configuration.ConfigurationSection;
import java.util.*;

public final class Kits {
    private final RyzaCore plugin;
    public Kits(RyzaCore plugin) { this.plugin = plugin; }

    public List<String> names() {
        ConfigurationSection s = plugin.getConfig().getConfigurationSection("kits");
        return s == null ? List.of("normal") : s.getKeys(false).stream().sorted().toList();
    }

    public void give(Player player, String name) {
        ConfigurationSection kit = plugin.getConfig().getConfigurationSection("kits." + name);
        if (kit == null) {
            player.sendMessage(Util.mm(plugin.getConfig().getString("prefix", "") + "<red>Bu kit bulunamadi. Kullanilabilir: <white>" + String.join(", ", names())));
            return;
        }
        if (!name.equalsIgnoreCase("normal") && !player.hasPermission("ryza.kit." + name) && !player.hasPermission("ryza.kit.admin")) {
            player.sendMessage(Util.mm(plugin.getConfig().getString("prefix", "") + "<red>Bu kiti kullanma yetkin yok."));
            return;
        }
        long cooldown = Math.max(0L, kit.getLong("cooldown-seconds", 86400L)) * 1000L;
        String key = "kit-cooldown." + name + "." + player.getUniqueId();
        long left = plugin.data.getLong(key) + cooldown - System.currentTimeMillis();
        if (!player.hasPermission("ryza.kit.admin") && left > 0) {
            long minutes = Math.max(1, left / 60000L);
            player.sendMessage(Util.mm(plugin.getConfig().getString("prefix", "") + "<yellow>Bu kiti tekrar almak icin " + minutes + " dakika beklemelisin."));
            return;
        }
        List<String> items = kit.getStringList("items");
        if (items.isEmpty()) {
            player.sendMessage(Util.mm(plugin.getConfig().getString("prefix", "") + "<red>Bu kitte esya tanimli degil."));
            return;
        }
        int given = 0;
        for (String entry : items) {
            String[] bits = entry.split(":", 2);
            Material material = Material.matchMaterial(bits[0].trim());
            if (material == null || material.isAir()) continue;
            int amount = 1;
            if (bits.length == 2) try { amount = Math.max(1, Math.min(64, Integer.parseInt(bits[1].trim()))); } catch (NumberFormatException ignored) {}
            Map<Integer, ItemStack> leftovers = player.getInventory().addItem(new ItemStack(material, amount));
            leftovers.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
            given++;
        }
        if (given == 0) {
            player.sendMessage(Util.mm(plugin.getConfig().getString("prefix", "") + "<red>Kit esyalari okunamadi."));
            return;
        }
        plugin.data.set(key, System.currentTimeMillis());
        plugin.data.save();
        player.sendMessage(Util.mm(plugin.getConfig().getString("prefix", "") + "<green>" + kit.getString("display-name", name) + " <gray>kitini aldin!"));
    }
}