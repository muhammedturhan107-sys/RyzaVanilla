package net.ryza.core;

import org.bukkit.configuration.file.YamlConfiguration;
import java.io.File;
import java.io.IOException;

public class Data {
    private final File file;
    private final YamlConfiguration y;

    public Data(RyzaCore pl) {
        pl.getDataFolder().mkdirs();
        file = new File(pl.getDataFolder(), "data.yml");
        y = YamlConfiguration.loadConfiguration(file);
    }
    public int getInt(String k) { return y.getInt(k); }
    public long getLong(String k) { return y.getLong(k); }
    public void set(String k, Object v) { y.set(k, v); }
    public int add(String k, int d) { int v = y.getInt(k) + d; y.set(k, v); return v; }
    public void save() { try { y.save(file); } catch (IOException ignored) {} }
}
