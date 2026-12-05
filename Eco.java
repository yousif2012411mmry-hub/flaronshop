package net.zshop;

import org.bukkit.entity.Player;

public interface Eco {
    double get(Player p);
    boolean take(Player p, double amount);
    void give(Player p, double amount);
}
