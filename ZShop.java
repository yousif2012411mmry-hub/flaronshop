package net.zshop;

import net.zshop.ShopData.Category;
import net.zshop.ShopData.Entry;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.CreatureSpawner;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockStateMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ZShop extends JavaPlugin implements Listener {

    private static final String PFX = "§6[Shop] §r";
    private static final int[] SLOTS = {
        10, 11, 12, 13, 14, 15, 16,
        19, 20, 21, 22, 23, 24, 25,
        28, 29, 30, 31, 32, 33, 34,
        37, 38, 39, 40, 41, 42, 43};
    private static final int CLOSE_SLOT = 49;

    private Eco eco;

    private static final class MainHolder implements InventoryHolder {
        Inventory inv;
        final Map<Integer, Category> cats = new HashMap<>();
        @Override public Inventory getInventory() { return inv; }
    }
    private static final class CatHolder implements InventoryHolder {
        Inventory inv;
        final Map<Integer, Entry> items = new HashMap<>();
        @Override public Inventory getInventory() { return inv; }
    }

    @Override public void onEnable() {
        Eco e = EssentialsEco.hook();
        String src = "EssentialsX";
        if (e == null && getServer().getPluginManager().getPlugin("Vault") != null) {
            try { e = VaultEco.hook(); src = "Vault"; } catch (Throwable ignored) { }
        }
        if (e == null) { e = new InternalEco(this); src = "internal (balances.yml)"; }
        eco = e;
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Economy: " + src);
    }

    @Override public void onDisable() {
        if (eco instanceof InternalEco ie) ie.save();
    }

    @Override public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        switch (c.getName().toLowerCase(Locale.ROOT)) {
            case "shop" -> {
                if (!(s instanceof Player p)) { s.sendMessage("Players only."); return true; }
                Category cat = a.length > 0 ? Category.find(a[0]) : null;
                if (cat != null) openCategory(p, cat); else openMain(p);
            }
            case "zbal" -> {
                if (!(s instanceof Player p)) { s.sendMessage("Players only."); return true; }
                p.sendMessage(PFX + "§7Money: §a$" + fmt(eco.get(p)));
            }
            case "zeco" -> {
                if (!s.hasPermission("zshop.admin")) { s.sendMessage("§cNo permission."); return true; }
                if (!(eco instanceof InternalEco ie)) { s.sendMessage("§cUsing EssentialsX/Vault economy, use /eco from that plugin."); return true; }
                if (a.length < 3) { s.sendMessage("§e/zeco <give|take|set> <player> <amount>"); return true; }
                Player t = Bukkit.getPlayerExact(a[1]);
                if (t == null) { s.sendMessage("§cPlayer not found."); return true; }
                double amt;
                try { amt = Double.parseDouble(a[2]); } catch (NumberFormatException ex) { s.sendMessage("§cBad amount."); return true; }
                switch (a[0].toLowerCase(Locale.ROOT)) {
                    case "give" -> ie.give(t, amt);
                    case "take" -> ie.take(t, Math.min(amt, ie.get(t)));
                    case "set" -> ie.set(t, amt);
                    default -> { s.sendMessage("§e/zeco <give|take|set> <player> <amount>"); return true; }
                }
                ie.save();
                s.sendMessage(PFX + "§a" + t.getName() + " now has $" + fmt(ie.get(t)));
            }
            default -> { return false; }
        }
        return true;
    }

    private void openMain(Player p) {
        MainHolder h = new MainHolder();
        h.inv = Bukkit.createInventory(h, 27, "Shop");
        int[] slots = {10, 11, 12, 13, 14, 15, 16};
        int i = 0;
        for (Category c : Category.values()) {
            ItemStack it = new ItemStack(c.icon);
            ItemMeta m = it.getItemMeta();
            m.setDisplayName("§e" + c.title);
            m.setLore(List.of("§7Click to open"));
            it.setItemMeta(m);
            h.inv.setItem(slots[i], it);
            h.cats.put(slots[i], c);
            i++;
        }
        p.openInventory(h.inv);
    }

    private void openCategory(Player p, Category cat) {
        CatHolder h = new CatHolder();
        h.inv = Bukkit.createInventory(h, 54, cat.title);
        for (int i = 0; i < cat.entries.size() && i < SLOTS.length; i++) {
            Entry e = cat.entries.get(i);
            h.inv.setItem(SLOTS[i], icon(e));
            h.items.put(SLOTS[i], e);
        }
        ItemStack close = new ItemStack(Material.BARRIER);
        ItemMeta m = close.getItemMeta();
        m.setDisplayName("§cBack");
        close.setItemMeta(m);
        h.inv.setItem(CLOSE_SLOT, close);
        p.openInventory(h.inv);
    }

    private ItemStack icon(Entry e) {
        ItemStack it = e.spawner() != null ? spawnerItem(e) : new ItemStack(e.mat(), Math.min(e.amount(), e.mat().getMaxStackSize()));
        ItemMeta m = it.getItemMeta();
        List<String> lore = new ArrayList<>();
        lore.add("§7Amount: §f" + e.amount());
        lore.add(e.buy() >= 0 ? "§aBuy: §f$" + fmt(e.buy()) + " §7(Left Click)" : "§8Can't buy");
        if (e.spawner() == null) {
            lore.add(e.sell() >= 0 ? "§cSell: §f$" + fmt(e.sell()) + " each §7(Right Click)" : "§8Can't sell");
            if (e.sell() >= 0) lore.add("§7Shift + Right Click: sell all");
        }
        m.setLore(lore);
        it.setItemMeta(m);
        return it;
    }

    private ItemStack spawnerItem(Entry e) {
        ItemStack it = new ItemStack(Material.SPAWNER);
        BlockStateMeta bsm = (BlockStateMeta) it.getItemMeta();
        CreatureSpawner cs = (CreatureSpawner) bsm.getBlockState();
        cs.setSpawnedType(e.spawner());
        bsm.setBlockState(cs);
        bsm.setDisplayName("§e" + e.name());
        it.setItemMeta(bsm);
        return it;
    }

    @EventHandler
    public void onDrag(InventoryDragEvent ev) {
        InventoryHolder h = ev.getView().getTopInventory().getHolder();
        if (h instanceof MainHolder || h instanceof CatHolder) ev.setCancelled(true);
    }

    @EventHandler
    public void onClick(InventoryClickEvent ev) {
        InventoryHolder h = ev.getView().getTopInventory().getHolder();
        if (!(h instanceof MainHolder) && !(h instanceof CatHolder)) return;
        ev.setCancelled(true);
        if (!(ev.getWhoClicked() instanceof Player p)) return;
        if (ev.getClickedInventory() == null || ev.getClickedInventory() != ev.getView().getTopInventory()) return;
        int slot = ev.getSlot();

        if (h instanceof MainHolder mh) {
            Category c = mh.cats.get(slot);
            if (c != null) openCategory(p, c);
            return;
        }
        CatHolder ch = (CatHolder) h;
        if (slot == CLOSE_SLOT) { openMain(p); return; }
        Entry e = ch.items.get(slot);
        if (e == null) return;

        ClickType t = ev.getClick();
        if (t == ClickType.LEFT || t == ClickType.SHIFT_LEFT) buy(p, e);
        else if (t == ClickType.RIGHT) sell(p, e, false);
        else if (t == ClickType.SHIFT_RIGHT) sell(p, e, true);
    }

    private void buy(Player p, Entry e) {
        if (e.buy() < 0) { p.sendMessage(PFX + "§cThis item can't be bought."); return; }
        if (!eco.take(p, e.buy())) { p.sendMessage(PFX + "§cNot enough money. Need §f$" + fmt(e.buy())); return; }
        ItemStack give = e.spawner() != null ? spawnerItem(e) : new ItemStack(e.mat(), e.amount());
        Map<Integer, ItemStack> left = p.getInventory().addItem(give);
        left.values().forEach(i -> p.getWorld().dropItemNaturally(p.getLocation(), i));
        String name = e.spawner() != null ? e.name() : pretty(e.mat());
        p.sendMessage(PFX + "§aBought §f" + e.amount() + "x " + name + " §afor §f$" + fmt(e.buy()));
    }

    private void sell(Player p, Entry e, boolean all) {
        if (e.spawner() != null || e.sell() < 0) { p.sendMessage(PFX + "§cThis item can't be sold."); return; }
        int have = 0;
        for (ItemStack it : p.getInventory().getStorageContents())
            if (it != null && it.getType() == e.mat()) have += it.getAmount();
        if (have == 0) { p.sendMessage(PFX + "§cYou don't have " + pretty(e.mat()) + "."); return; }
        int n = all ? have : 1;
        p.getInventory().removeItem(new ItemStack(e.mat(), n));
        double gain = n * e.sell();
        eco.give(p, gain);
        p.sendMessage(PFX + "§aSold §f" + n + "x " + pretty(e.mat()) + " §afor §f$" + fmt(gain));
    }

    private static String fmt(double d) {
        if (d == Math.floor(d)) return String.format(Locale.US, "%,d", (long) d);
        return String.format(Locale.US, "%,.2f", d);
    }

    private static String pretty(Material m) {
        StringBuilder sb = new StringBuilder();
        for (String w : m.name().toLowerCase(Locale.ROOT).split("_"))
            sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1)).append(' ');
        return sb.toString().trim();
    }
                     }
