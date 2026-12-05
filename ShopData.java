package net.zshop;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;

import java.util.List;

public final class ShopData {
    private ShopData() { }

    public record Entry(Material mat, EntityType spawner, String name, int amount, double buy, double sell) { }

    public enum Category {
        GEAR("Gear Shop", Material.END_CRYSTAL, List.of(
            e(Material.OBSIDIAN, 64, 5200, -1),
            e(Material.RESPAWN_ANCHOR, 64, 8000, -1),
            e(Material.END_CRYSTAL, 16, 3500, -1),
            e(Material.TOTEM_OF_UNDYING, 1, 4000, -1),
            e(Material.ENDER_PEARL, 16, 2000, 10),
            e(Material.EXPERIENCE_BOTTLE, 64, 2500, -1),
            e(Material.SHULKER_BOX, 1, 5000, -1),
            e(Material.SHIELD, 1, 500, -1),
            e(Material.CROSSBOW, 1, 1200, -1),
            e(Material.FIREWORK_ROCKET, 16, 500, -1),
            e(Material.ENCHANTING_TABLE, 1, 1500, -1),
            e(Material.ENDER_CHEST, 1, 1500, -1))),

        BREWING("Brewing Shop", Material.BREWING_STAND, List.of(
            e(Material.GHAST_TEAR, 16, 2000, -1),
            e(Material.NETHER_WART, 16, 1500, -1),
            e(Material.FERMENTED_SPIDER_EYE, 16, 500, -1),
            e(Material.SPIDER_EYE, 16, 450, -1),
            e(Material.MAGMA_CREAM, 16, 500, -1),
            e(Material.RABBIT_FOOT, 16, 1000, -1),
            e(Material.DRAGON_BREATH, 1, 500, -1),
            e(Material.PUFFERFISH, 16, 1000, -1),
            e(Material.GLISTERING_MELON_SLICE, 16, 1000, -1),
            e(Material.BLAZE_POWDER, 1, 2000, -1))),

        FOOD("Food Shop", Material.GOLDEN_APPLE, List.of(
            e(Material.BREAD, 16, 350, -1),
            e(Material.COOKED_CHICKEN, 16, 500, -1),
            e(Material.COOKED_BEEF, 16, 800, -1),
            e(Material.GOLDEN_CARROT, 16, 2000, -1),
            e(Material.GOLDEN_APPLE, 16, 4000, -1))),

        SPAWNERS("Spawners Shop", Material.SPAWNER, List.of(
            sp(EntityType.PIG, "Pig Spawner", 30000),
            sp(EntityType.COW, "Cow Spawner", 50000),
            sp(EntityType.ZOMBIE, "Zombie Spawner", 80000),
            sp(EntityType.SKELETON, "Skeleton Spawner", 100000),
            sp(EntityType.BLAZE, "Blaze Spawner", 350000),
            sp(EntityType.IRON_GOLEM, "Iron Golem Spawner", 1250000))),

        FARMING("Farming Shop", Material.WHEAT, List.of(
            e(Material.WHEAT, 1, 50, 3),
            e(Material.CACTUS, 1, 30, 3),
            e(Material.MELON_SLICE, 1, 10, 1),
            e(Material.SUGAR_CANE, 1, 60, 30),
            e(Material.BEETROOT, 1, 20, 3),
            e(Material.GLOW_BERRIES, 1, 20, 2),
            e(Material.POTATO, 1, 20, 8),
            e(Material.CARROT, 1, 10, 5),
            e(Material.PUMPKIN, 1, 50, 5),
            e(Material.BAMBOO, 1, 30, 8),
            e(Material.SWEET_BERRIES, 1, 180, 8),
            e(Material.TROPICAL_FISH, 1, -1, 8),
            e(Material.KELP, 1, -1, 2),
            e(Material.GOLD_NUGGET, 1, -1, 1),
            e(Material.PUMPKIN_SEEDS, 1, 30, 2),
            e(Material.MELON_SEEDS, 1, 30, 2),
            e(Material.WHEAT_SEEDS, 1, 30, 2),
            e(Material.BEETROOT_SEEDS, 1, 30, 2),
            e(Material.COCOA_BEANS, 1, 30, 2))),

        MOBDROPS("Mob Drops Shop", Material.BONE, List.of(
            e(Material.BONE, 1, -1, 1),
            e(Material.ARROW, 1, 25, 1),
            e(Material.ROTTEN_FLESH, 1, -1, 1),
            e(Material.SPIDER_EYE, 1, -1, 1),
            e(Material.STRING, 1, -1, 1),
            e(Material.GUNPOWDER, 1, 4, 2),
            e(Material.SUGAR, 1, -1, 6),
            e(Material.SLIME_BALL, 1, 20, 1),
            e(Material.BLAZE_ROD, 1, 20, 3),
            e(Material.MAGMA_CREAM, 1, 20, 3),
            e(Material.POPPY, 1, -1, 1),
            e(Material.GHAST_TEAR, 1, 20, 8),
            e(Material.PHANTOM_MEMBRANE, 1, 200, 8),
            e(Material.GLOW_INK_SAC, 1, 20, 2),
            e(Material.BEEF, 1, -1, 1),
            e(Material.PORKCHOP, 1, -1, 1),
            e(Material.LEATHER, 1, 3, 1),
            e(Material.BLACK_DYE, 1, 25, 1))),

        ORES("Ores Shop", Material.DIAMOND, List.of(
            e(Material.LAPIS_LAZULI, 1, -1, 2),
            e(Material.REDSTONE, 1, -1, 3),
            e(Material.IRON_INGOT, 1, -1, 4),
            e(Material.GOLD_INGOT, 1, -1, 3.5),
            e(Material.DIAMOND, 1, -1, 35),
            e(Material.EMERALD, 1, -1, 30),
            e(Material.NETHERITE_INGOT, 1, -1, 250),
            e(Material.COPPER_INGOT, 1, -1, 3),
            e(Material.COAL, 1, -1, 3),
            e(Material.QUARTZ, 1, -1, 0.5),
            e(Material.AMETHYST_SHARD, 1, -1, 1)));

        public final String title;
        public final Material icon;
        public final List<Entry> entries;

        Category(String title, Material icon, List<Entry> entries) {
            this.title = title; this.icon = icon; this.entries = entries;
        }

        public static Category find(String s) {
            String k = s.toLowerCase().replace(" ", "").replace("_", "").replace("shop", "");
            for (Category c : values()) {
                String n = c.name().toLowerCase();
                if (n.equals(k) || n.startsWith(k) && k.length() >= 3) return c;
            }
            return null;
        }
    }

    private static Entry e(Material m, int amt, double buy, double sell) { return new Entry(m, null, null, amt, buy, sell); }
    private static Entry sp(EntityType t, String name, double buy) { return new Entry(Material.SPAWNER, t, name, 1, buy, -1); }
              }
