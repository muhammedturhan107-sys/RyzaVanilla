package net.ryza.core;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.entity.Player;

public final class Util {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private Util() {}

    public static Component mm(String s) { return MM.deserialize(s); }
    public static Component item(String s) { return mm(s).decoration(TextDecoration.ITALIC, false); }
    public static String legacy(String s) { return LegacyComponentSerializer.legacySection().serialize(mm(s)); }

    public static void connect(Player p, String server) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeUTF("Connect");
        out.writeUTF(server);
        p.sendPluginMessage(RyzaCore.get(), "BungeeCord", out.toByteArray());
    }
}
