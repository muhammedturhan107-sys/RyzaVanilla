package net.ryza.core;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;
import java.util.List;

public class Selector implements Listener {
    private final RyzaCore pl;
    private final NamespacedKey key;

    public static class Holder implements InventoryHolder {
        @Override public Inventory getInventory() { return null; }
    }

    public Selector(RyzaCore pl) {
        this.pl = pl;
        this.key = new NamespacedKey(pl, "selector");
    }

    public ItemStack item() {
        ItemStack i = new ItemStack(Material.COMPASS);
        ItemMeta m = i.getItemMeta();
        m.displayName(Util.item("<green><bold>Oyun Seçici <gray>(Sağ Tık)"));
        m.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) 1);
        i.setItemMeta(m);
        return i;
    }

    public void open(Player p) {
        Inventory inv = Bukkit.createInventory(new Holder(), 27, Util.mm("<dark_gray>Oyun Seç"));
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta pm = pane.getItemMeta();
        pm.displayName(Component.text(" "));
        pane.setItemMeta(pm);
        for (int s = 0; s < 27; s++) inv.setItem(s, pane);
        for (int i = 0; i < Modes.ALL.size(); i++) {
            Modes.Mode md = Modes.ALL.get(i);
            ItemStack it = new ItemStack(md.icon());
            ItemMeta m = it.getItemMeta();
            m.displayName(Util.item(md.color() + "<bold>" + md.name()));
            m.lore(List.of(Util.item("<gray>" + md.desc()), Util.item(""), Util.item("<yellow>Tıkla ve bağlan!")));
            it.setItemMeta(m);
            inv.setItem(11 + i, it);
        }
        p.openInventory(inv);
    }

    public void go(Player p, Modes.Mode md) {
        p.sendMessage(Util.mm(pl.getConfig().getString("prefix", "") + md.color() + md.name() + " <gray>dünyasına ışınlanılıyor..."));
        pl.go(p, md.id());
    }

    @EventHandler
    public void click(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof Holder)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        int idx = e.getRawSlot() - 11;
        if (idx >= 0 && idx < Modes.ALL.size()) {
            p.closeInventory();
            go(p, Modes.ALL.get(idx));
        }
    }

    @EventHandler
    public void interact(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (e.getHand() != EquipmentSlot.HAND) return;
        ItemStack it = e.getItem();
        if (it == null || !it.hasItemMeta()) return;
        if (it.getItemMeta().getPersistentDataContainer().has(key, PersistentDataType.BYTE)) {
            e.setCancelled(true);
            open(e.getPlayer());
        }
    }
}
