package net.zshop;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.math.BigDecimal;

public final class EssentialsEco implements Eco {
    private final Plugin ess;
    private final Method getUser;

    private EssentialsEco(Plugin ess, Method getUser) { this.ess = ess; this.getUser = getUser; }

    public static Eco hook() {
        try {
            Plugin ess = Bukkit.getPluginManager().getPlugin("Essentials");
            if (ess == null) return null;
            Method m = ess.getClass().getMethod("getUser", Player.class);
            return new EssentialsEco(ess, m);
        } catch (Throwable t) {
            return null;
        }
    }

    private Object user(Player p) throws Exception { return getUser.invoke(ess, p); }

    private BigDecimal money(Object u) throws Exception {
        return (BigDecimal) u.getClass().getMethod("getMoney").invoke(u);
    }

    private void set(Object u, BigDecimal v) throws Exception {
        u.getClass().getMethod("setMoney", BigDecimal.class).invoke(u, v);
    }

    @Override public double get(Player p) {
        try { return money(user(p)).doubleValue(); } catch (Throwable t) { return 0; }
    }

    @Override public boolean take(Player p, double a) {
        try {
            Object u = user(p);
            BigDecimal bal = money(u), amt = BigDecimal.valueOf(a);
            if (bal.compareTo(amt) < 0) return false;
            set(u, bal.subtract(amt));
            return true;
        } catch (Throwable t) { return false; }
    }

    @Override public void give(Player p, double a) {
        try {
            Object u = user(p);
            set(u, money(u).add(BigDecimal.valueOf(a)));
        } catch (Throwable t) { t.printStackTrace(); }
    }
}
