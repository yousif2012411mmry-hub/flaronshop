package net.zshop;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public final class InternalEco implements Eco {
    private final File file;
    private final YamlConfiguration cfg;

    public InternalEco(ZShop plugin) {
        plugin.getDataFolder().mkdirs();
        file = new File(plugin.getDataFolder(), "balances.yml");
        cfg = YamlConfiguration.loadConfiguration(file);
    }
    private String key(UUID id) { return id.toString(); }
    @Override public double get(Player p) { return cfg.getDouble(key(p.getUniqueId()), 0.0); }
    @Override public boolean take(Player p, double a) {
        double b = get(p);
        if (b < a) return false;
        cfg.set(key(p.getUniqueId()), b - a);
        return true;
    }
    @Override public void give(Player p, double a) { cfg.set(key(p.getUniqueId()), get(p) + a); }
    public void set(Player p, double a) { cfg.set(key(p.getUniqueId()), Math.max(0, a)); }
    public void save() { try { cfg.save(file); } catch (IOException ignored) { } }
                                                             }
