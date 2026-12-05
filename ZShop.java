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
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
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

    private static final int SELL_AREA = 45;
    private static final int SELL_CONFIRM = 49;

    private Eco eco;
    private final Map<Material, Double> sellPrices = new HashMap<>();

    /* ---------------- holders ---------------- */
    private static final class MainHolder implements InventoryHolder {
        Inventory inv;
        final Map<Integer, Category> cats = new HashMap<>();
        @Override public Inventory getInventory() { return inv; }
    }
    private static final class CatHolder implements InventoryHolder {
        Inventory inv;
        Category cat;
        final Map<Integer, Entry> items = new HashMap<>();
        @Override public Inventory getInventory() { return inv; }
    }
    private static final class QtyHolder implements InventoryHolder {
        Inventory inv;
        Category cat;
        Entry e;
        boolean buy;
        int qty = 1;
        int max = 64;
        @Override public Inventory getInventory() { return inv; }
    }
    private static final class SellHolder implements InventoryHolder {
        Inventory inv;
        @Override public Inventory getInventory() { return inv; }
    }

    /* ---------------- lifecycle ---------------- */
    @Override public void onEnable() {
        for (Category c : Category.values())
            for (Entry e : c.entries)
                if (e.spawner() == null && e.sell() >= 0) sellPrices.merge(e.mat(), e.sell(), Double::max);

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

    /* ---------------- commands ---------------- */
    @Override public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        switch (c.getName().toLowerCase(Locale.ROOT)) {
            case "shop" -> {
                if (!(s instanceof Player p)) { s.sendMessage("Players only."); return true; }
                Category cat = a.length > 0 ? Category.find(a[0]) : null;
                if (cat != null) openCategory(p, cat); else openMain(p);
            }
            case "sell" -> {
                if (!(s instanceof Player p)) { s.sendMessage("Players only."); return true; }
                openSell(p);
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

    /** EssentialsX عنده /sell خاص فيه، فنمسكه قبله ونفتح منيو البيع تبعنا. */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onCmd(PlayerCommandPreprocessEvent ev) {
        String m = ev.getMessage().trim().toLowerCase(Locale.ROOT);
        if (m.equals("/sell") || m.startsWith("/sell ")) {
            ev.setCancelled(true);
            openSell(ev.getPlayer());
        }
    }

    /* ---------------- main + category GUIs ---------------- */
    private void openMain(Player p) {
        MainHolder h = new MainHolder();
        h.inv = Bukkit.createInventory(h, 27, "Shop");
        int[] slots = {10, 11, 12, 13, 14, 15, 16};
        int i = 0;
        for (Category c : Category.values()) {
            h.inv.setItem(slots[i], named(c.icon, "§e" + c.title, "§7Click to open"));
            h.cats.put(slots[i], c);
            i++;
        }
        p.openInventory(h.inv);
    }

    private void openCategory(Player p, Category cat) {
        CatHolder h = new CatHolder();
        h.cat = cat;
        h.inv = Bukkit.createInventory(h, 54, cat.title);
        for (int i = 0; i < cat.entries.size() && i < SLOTS.length; i++) {
            Entry e = cat.entries.get(i);
            h.inv.setItem(SLOTS[i], icon(e));
            h.items.put(SLOTS[i], e);
        }
        h.inv.setItem(CLOSE_SLOT, named(Material.BARRIER, "§cBack"));
        p.openInventory(h.inv);
    }

    private ItemStack icon(Entry e) {
        ItemStack it = e.spawner() != null ? spawnerItem(e) : new ItemStack(e.mat(), Math.min(e.amount(), e.mat().getMaxStackSize()));
        ItemMeta m = it.getItemMeta();
        List<String> lore = new ArrayList<>();
        lore.add("§7Amount: §f" + e.amount());
        lore.add(e.buy() >= 0 ? "§aBuy: §f$" + fmt(e.buy()) + " §7(Left Click)" : "§8Can't buy");
        if (e.spawner() == null)
            lore.add(e.sell() >= 0 ? "§cSell: §f$" + fmt(e.sell()) + " each §7(Right Click)" : "§8Can't sell");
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

    /* ---------------- quantity GUI ---------------- */
    private void openQty(Player p, Category cat, Entry e, boolean buy) {
        QtyHolder q = new QtyHolder();
        q.cat = cat; q.e = e; q.buy = buy;
        if (buy) {
            q.max = 64;
        } else {
            int have = count(p, e.mat());
            if (have == 0) { p.sendMessage(PFX + "§cYou don't have " + pretty(e.mat()) + "."); return; }
            q.max = Math.min(64, have);
        }
        String name = e.spawner() != null ? e.name() : pretty(e.mat());
        q.inv = Bukkit.createInventory(q, 54, (buy ? "Buying " : "Selling ") + name);
        fillQty(q);
        p.openInventory(q.inv);
    }

    private double unit(Entry e, boolean buy) {
        return buy ? e.buy() / e.amount() : e.sell();
    }

    private void fillQty(QtyHolder q) {
        Inventory inv = q.inv;
        inv.clear();
        double unit = unit(q.e, q.buy);
        double total = round2(unit * q.qty);

        inv.setItem(10, named(Material.RED_CONCRETE, "§cCancel"));
        inv.setItem(16, named(Material.LIME_CONCRETE, q.buy ? "§aConfirm purchase" : "§aConfirm sale",
            "§7Quantity: §f" + q.qty, "§7Total: §f$" + fmt(total)));

        ItemStack disp = q.e.spawner() != null ? spawnerItem(q.e) : new ItemStack(q.e.mat());
        disp.setAmount(q.qty);
        ItemMeta dm = disp.getItemMeta();
        dm.setLore(List.of("§7Price each: §f$" + fmt(unit), "§7Quantity: §f" + q.qty, "§7Total: §f$" + fmt(total)));
        disp.setItemMeta(dm);
        inv.setItem(13, disp);

        inv.setItem(22, named(Material.LIGHT_GRAY_STAINED_GLASS_PANE, "§e" + (q.buy ? "Cost" : "You get") + ": §f$" + fmt(total),
            "§7Quantity: §f" + q.qty + " §7(max " + q.max + ")"));

        int[] redSlots = {27, 28, 29};
        int[] redVals = {64, 10, 1};
        int[] greenSlots = {33, 34, 35};
        int[] greenVals = {1, 10, 64};
        for (int i = 0; i < 3; i++) {
            ItemStack r = named(Material.RED_STAINED_GLASS_PANE, "§c-" + redVals[i]);
            r.setAmount(redVals[i]);
            inv.setItem(redSlots[i], r);
            ItemStack g = named(Material.LIME_STAINED_GLASS_PANE, "§a+" + greenVals[i]);
            g.setAmount(greenVals[i]);
            inv.setItem(greenSlots[i], g);
        }
    }

    private static int delta(int slot) {
        return switch (slot) {
            case 27 -> -64;
            case 28 -> -10;
            case 29 -> -1;
            case 33 -> 1;
            case 34 -> 10;
            case 35 -> 64;
            default -> 0;
        };
    }

    private void doBuy(Player p, Entry e, int n) {
        double total = round2(unit(e, true) * n);
        if (!eco.take(p, total)) { p.sendMessage(PFX + "§cNot enough money. Need §f$" + fmt(total)); return; }
        int maxStack = e.spawner() != null ? 64 : e.mat().getMaxStackSize();
        int left = n;
        while (left > 0) {
            int c = Math.min(left, maxStack);
            ItemStack it = e.spawner() != null ? spawnerItem(e) : new ItemStack(e.mat());
            it.setAmount(c);
            Map<Integer, ItemStack> over = p.getInventory().addItem(it);
            over.values().forEach(i -> p.getWorld().dropItemNaturally(p.getLocation(), i));
            left -= c;
        }
        String name = e.spawner() != null ? e.name() : pretty(e.mat());
        p.sendMessage(PFX + "§aBought §f" + n + "x " + name + " §afor §f$" + fmt(total));
    }

    private void doSell(Player p, Entry e, int n) {
        int have = count(p, e.mat());
        if (have == 0) { p.sendMessage(PFX + "§cYou don't have " + pretty(e.mat()) + "."); return; }
        n = Math.min(n, have);
        p.getInventory().removeItem(new ItemStack(e.mat(), n));
        double gain = round2(e.sell() * n);
        eco.give(p, gain);
        p.sendMessage(PFX + "§aSold §f" + n + "x " + pretty(e.mat()) + " §afor §f$" + fmt(gain));
    }

    private int count(Player p, Material m) {
        int have = 0;
        for (ItemStack it : p.getInventory().getStorageContents())
            if (it != null && it.getType() == m) have += it.getAmount();
        return have;
    }

    /* ---------------- /sell GUI ---------------- */
    private void openSell(Player p) {
        SellHolder h = new SellHolder();
        h.inv = Bukkit.createInventory(h, 54, "Sell Items");
        for (int i = SELL_AREA; i < 54; i++)
            h.inv.setItem(i, named(Material.GRAY_STAINED_GLASS_PANE, " "));
        updateSellTotal(h);
        p.openInventory(h.inv);
        p.sendMessage(PFX + "§7Put items inside, then click §aSell§7. Only items sold in the shop are accepted.");
    }

    private boolean sellable(ItemStack it) {
        return it != null && sellPrices.containsKey(it.getType());
    }

    private double sellTotal(SellHolder h) {
        double total = 0;
        for (int i = 0; i < SELL_AREA; i++) {
            ItemStack it = h.inv.getItem(i);
            if (it != null && it.getType() != Material.AIR && sellable(it))
                total += sellPrices.get(it.getType()) * it.getAmount();
        }
        return round2(total);
    }

    private void updateSellTotal(SellHolder h) {
        h.inv.setItem(SELL_CONFIRM, named(Material.LIME_CONCRETE, "§aSell",
            "§7Total: §f$" + fmt(sellTotal(h)), "§7Click to sell everything inside"));
    }

    private void deny(Player p, ItemStack it) {
        p.sendMessage(PFX + "§cYou can't sell this item: §f" + pretty(it.getType()));
    }

    private void confirmSell(Player p, SellHolder h) {
        double total = 0;
        int items = 0;
        for (int i = 0; i < SELL_AREA; i++) {
            ItemStack it = h.inv.getItem(i);
            if (it != null && it.getType() != Material.AIR && sellable(it)) {
                total += sellPrices.get(it.getType()) * it.getAmount();
                items += it.getAmount();
                h.inv.setItem(i, null);
            }
        }
        total = round2(total);
        if (items == 0) { p.sendMessage(PFX + "§cNothing to sell."); return; }
        eco.give(p, total);
        p.sendMessage(PFX + "§aSold §f" + items + " items §afor §f$" + fmt(total));
        Bukkit.getScheduler().runTask(this, p::closeInventory);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent ev) {
        if (!(ev.getInventory().getHolder() instanceof SellHolder h)) return;
        if (!(ev.getPlayer() instanceof Player p)) return;
        for (int i = 0; i < SELL_AREA; i++) {
            ItemStack it = h.inv.getItem(i);
            if (it == null || it.getType() == Material.AIR) continue;
            h.inv.setItem(i, null);
            Map<Integer, ItemStack> over = p.getInventory().addItem(it);
            over.values().forEach(x -> p.getWorld().dropItemNaturally(p.getLocation(), x));
        }
    }

    private void handleSellClick(InventoryClickEvent ev, SellHolder sh) {
        if (!(ev.getWhoClicked() instanceof Player p)) return;
        Inventory top = ev.getView().getTopInventory();
        if (ev.getClickedInventory() == null) return;
        boolean inTop = ev.getClickedInventory() == top;
        InventoryAction act = ev.getAction();

        if (act == InventoryAction.COLLECT_TO_CURSOR) { ev.setCancelled(true); return; }

        if (inTop) {
            int slot = ev.getRawSlot();
            if (slot >= SELL_AREA) {
                ev.setCancelled(true);
                if (slot == SELL_CONFIRM) confirmSell(p, sh);
                return;
            }
            ItemStack incoming = null;
            switch (act) {
                case PLACE_ALL, PLACE_ONE, PLACE_SOME, SWAP_WITH_CURSOR -> incoming = ev.getCursor();
                case HOTBAR_SWAP -> {
                    int b = ev.getHotbarButton();
                    incoming = b >= 0 ? p.getInventory().getItem(b) : p.getInventory().getItemInOffHand();
                }
                default -> { }
            }
            if (incoming != null && incoming.getType() != Material.AIR && !sellable(incoming)) {
                ev.setCancelled(true);
                deny(p, incoming);
                return;
            }
        } else if (act == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            ItemStack cur = ev.getCurrentItem();
            if (cur != null && cur.getType() != Material.AIR && !sellable(cur)) {
                ev.setCancelled(true);
                deny(p, cur);
                return;
            }
        }
        Bukkit.getScheduler().runTask(this, () -> updateSellTotal(sh));
    }

    /* ---------------- clicks ---------------- */
    @EventHandler
    public void onDrag(InventoryDragEvent ev) {
        Inventory top = ev.getView().getTopInventory();
        InventoryHolder h = top.getHolder();
        if (h instanceof SellHolder sh) {
            ItemStack cursor = ev.getOldCursor();
            for (int raw : ev.getRawSlots()) {
                if (raw < top.getSize() && raw >= SELL_AREA) { ev.setCancelled(true); return; }
                if (raw < SELL_AREA && !sellable(cursor)) {
                    ev.setCancelled(true);
                    if (ev.getWhoClicked() instanceof Player p) deny(p, cursor);
                    return;
                }
            }
            Bukkit.getScheduler().runTask(this, () -> updateSellTotal(sh));
            return;
        }
        if (h instanceof MainHolder || h instanceof CatHolder || h instanceof QtyHolder) ev.setCancelled(true);
    }

    @EventHandler
    public void onClick(InventoryClickEvent ev) {
        Inventory top = ev.getView().getTopInventory();
        InventoryHolder h = top.getHolder();
        if (h instanceof SellHolder sh) { handleSellClick(ev, sh); return; }
        if (!(h instanceof MainHolder) && !(h instanceof CatHolder) && !(h instanceof QtyHolder)) return;
        ev.setCancelled(true);
        if (!(ev.getWhoClicked() instanceof Player p)) return;
        int slot = ev.getRawSlot();
        if (slot < 0 || slot >= top.getSize()) return;

        if (h instanceof MainHolder mh) {
            Category c = mh.cats.get(slot);
            if (c != null) openCategory(p, c);
            return;
        }

        if (h instanceof QtyHolder q) {
            if (slot == 10) { openCategory(p, q.cat); return; }
            if (slot == 16) {
                if (q.buy) doBuy(p, q.e, q.qty); else doSell(p, q.e, q.qty);
                openCategory(p, q.cat);
                return;
            }
            int d = delta(slot);
            if (d != 0) {
                q.qty = Math.max(1, Math.min(q.max, q.qty + d));
                fillQty(q);
            }
            return;
        }

        CatHolder ch = (CatHolder) h;
        if (slot == CLOSE_SLOT) { openMain(p); return; }
        Entry e = ch.items.get(slot);
        if (e == null) return;

        switch (ev.getClick()) {
            case LEFT, SHIFT_LEFT -> {
                if (e.buy() < 0) { p.sendMessage(PFX + "§cThis item can't be bought."); return; }
                openQty(p, ch.cat, e, true);
            }
            case RIGHT, SHIFT_RIGHT -> {
                if (e.spawner() != null || e.sell() < 0) { p.sendMessage(PFX + "§cThis item can't be sold."); return; }
                openQty(p, ch.cat, e, false);
            }
            default -> { }
        }
    }

    /* ---------------- utils ---------------- */
    private static ItemStack named(Material m, String name, String... lore) {
        ItemStack it = new ItemStack(m);
        ItemMeta mt = it.getItemMeta();
        mt.setDisplayName(name);
        if (lore.length > 0) mt.setLore(List.of(lore));
        it.setItemMeta(mt);
        return it;
    }

    private static double round2(double v) { return Math.round(v * 100.0) / 100.0; }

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
