package net.ryza.core;

import org.bukkit.Material;
import java.util.List;

public final class Modes {
    public record Mode(String id, String name, String color, Material pad, Material icon, String desc) {}

    public static final List<Mode> ALL = List.of(
        new Mode("smp", "SMP", "<green>", Material.LIME_CONCRETE, Material.GRASS_BLOCK, "Klasik hayatta kalma"),
        new Mode("skyblock", "SkyBlock", "<aqua>", Material.LIGHT_BLUE_CONCRETE, Material.OAK_SAPLING, "Gökteki adanı büyüt"),
        new Mode("boxpvp", "BoxPvP", "<red>", Material.RED_CONCRETE, Material.DIAMOND_SWORD, "Hızlı ve sert PvP"),
        new Mode("towny", "Towny", "<gold>", Material.ORANGE_CONCRETE, Material.BELL, "Şehrini kur, savaşa katıl"),
        new Mode("practice", "Practice", "<light_purple>", Material.PURPLE_CONCRETE, Material.ENDER_PEARL, "Düello ve ELO sıralaması")
    );

    private Modes() {}
}
