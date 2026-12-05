package net.zshop;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.RegisteredServiceProvider;

public final class VaultEco implements Eco {
    private final Economy econ;
    private VaultEco(Economy e) { this.econ = e; }

    public static Eco hook() {
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        return rsp == null ? null : new VaultEco(rsp.getProvider());
    }
    @Override public double get(Player p) { return econ.getBalance(p); }
    @Override public boolean take(Player p, double a) {
        return econ.has(p, a) && econ.withdrawPlayer(p, a).transactionSuccess();
    }
    @Override public void give(Player p, double a) { econ.depositPlayer(p, a); }
}
