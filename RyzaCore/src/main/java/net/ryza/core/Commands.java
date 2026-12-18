package net.ryza.core;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import java.util.List;

public class Commands implements CommandExecutor, TabCompleter {
    private final RyzaCore pl;
    public Commands(RyzaCore pl) { this.pl = pl; }

    private String prefix() { return pl.getConfig().getString("prefix", ""); }
    private void say(CommandSender s, String m) { s.sendMessage(Util.mm(prefix() + m)); }

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        String n = c.getName().toLowerCase();
        switch (n) {
            case "lobi" -> {
                if (s instanceof Player p) pl.go(p, "lobby");
            }
            case "oyunlar" -> { if (s instanceof Player p) pl.selector.open(p); }
            case "smp", "skyblock", "boxpvp", "towny", "practice" -> {
                if (s instanceof Player p) Modes.ALL.stream().filter(m -> m.id().equals(n)).findFirst().ifPresent(m -> pl.selector.go(p, m));
            }
            case "depo" -> {
                if (s instanceof Player p) pl.depots.open(p);
                else say(s, "<red>Bu komut sadece oyuncular tarafindan kullanilabilir.");
            }
            case "sb" -> {
                if (s instanceof Player p) {
                    boolean enabled = pl.hud.toggleScoreboard(p);
                    say(p, enabled ? "<green>Skor tablosu acildi." : "<yellow>Skor tablosu kapatildi.");
                }
            }
            case "odul" -> { if (s instanceof Player p) pl.features.daily(p); }
            case "sc" -> {
                if (!s.hasPermission("ryza.staffchat")) { say(s, "<red>Yetkin yok."); return true; }
                if (a.length == 0) { say(s, "<gray>Kullanim: /sc <mesaj>"); return true; }
                pl.features.staff(s, String.join(" ", a));
            }
            case "bakim" -> {
                if (!s.hasPermission("ryza.admin")) { say(s, "<red>Yetkin yok."); return true; }
                if (a.length == 0) { say(s, "<gray>Kullanim: /bakim ac|kapat"); return true; }
                boolean on = a[0].equalsIgnoreCase("ac") || a[0].equalsIgnoreCase("aç") || a[0].equalsIgnoreCase("on");
                pl.getConfig().set("maintenance.enabled", on);
                pl.saveConfig();
                say(s, on ? "<yellow>Bakim modu acildi." : "<green>Bakim modu kapatildi.");
                if (on) for (Player p : pl.getServer().getOnlinePlayers()) {
                    if (!p.hasPermission("ryza.bakim.bypass")) p.kick(Util.mm(pl.getConfig().getString("maintenance.kick-message", "<red>Bakimda")));
                }
            }
            case "build" -> {
                if (!(s instanceof Player p) || !p.hasPermission("ryza.build")) { say(s, "<red>Yetkin yok."); return true; }
                say(s, pl.toggleBuild(p) ? "<green>Insaat modu acik." : "<yellow>Insaat modu kapali.");
            }
            case "ryza" -> {
                if (!s.hasPermission("ryza.admin")) { say(s, "<red>Yetkin yok."); return true; }
                if (a.length == 0) { say(s, "<gray>/ryza reload | lobiyikur | bilgi"); return true; }
                switch (a[0].toLowerCase()) {
                    case "reload" -> { pl.reloadConfig(); say(s, "<green>Ayarlar yenilendi."); }
                    case "lobiyikur" -> {
                        if (pl.lobby == null || pl.lobby.world == null) { say(s, "<red>Lobi yok."); return true; }
                        pl.lobby.build();
                        say(s, "<green>Lobi yeniden kuruldu.");
                    }
                    default -> say(s, "<gray>Online: <white>" + pl.getServer().getOnlinePlayers().size());
                }
            }
            default -> { }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
        if (a.length == 1) {
            if (c.getName().equalsIgnoreCase("ryza")) return List.of("reload", "lobiyikur", "bilgi");
            if (c.getName().equalsIgnoreCase("bakim")) return List.of("ac", "kapat");
        }
        return List.of();
    }
}
