package id.my.javrock.fish;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ItemFactory {

    private static final long MIN_COOLDOWN_MILLIS = 4L * 24L * 60L * 60L * 1000L; // Minimal 4 hari
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter
            .ofPattern("dd-MM-yyyy HH:mm 'WIB'")
            .withZone(ZoneId.of("Asia/Jakarta"));

    private final NamespacedKey rodTierKey;
    private final NamespacedKey rareFishIdKey;
    private final NamespacedKey fishPointsKey;
    private final NamespacedKey blastLevelKey;
    private final NamespacedKey expiryEpochKey;

    public ItemFactory(Plugin plugin) {
        this.rodTierKey = new NamespacedKey(plugin, "rod_tier");
        this.rareFishIdKey = new NamespacedKey(plugin, "rare_fish_id");
        this.fishPointsKey = new NamespacedKey(plugin, "fish_points");
        this.blastLevelKey = new NamespacedKey(plugin, "blast_level");
        this.expiryEpochKey = new NamespacedKey(plugin, "blast_expiry_ms");
    }

    public ItemStack createTier5Rod() {
        ItemStack item = new ItemStack(Material.FISHING_ROD, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(TextUtil.color("&6&lPancingan Tier 5 &8[&eMythic&8]"));
            meta.setCustomModelData(1005);
            meta.addEnchant(Enchantment.LUCK_OF_THE_SEA, 5, true);
            meta.addEnchant(Enchantment.LURE, 4, true);
            meta.addEnchant(Enchantment.UNBREAKING, 5, true);
            meta.setLore(TextUtil.colorList(List.of(
                    "&7Pancingan tingkat tertinggi di Javrock SMP.",
                    "&7Bonus peluang ikan langka: &a+25%"
            )));
            meta.getPersistentDataContainer().set(rodTierKey, PersistentDataType.INTEGER, 5);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createMythicFin() {
        return createRareFish("mythic_fin", Material.TROPICAL_FISH, 2001, 250, List.of(
                "&7Ikan langka dari kedalaman.",
                "&7Jual ke NPC/perintah untuk &e250 PlayerPoints"
        ));
    }

    public ItemStack createAbyssalLeviathan() {
        return createRareFish("abyssal_leviathan", Material.COD, 2002, 750, List.of(
                "&7Sangat langka di perairan dalam.",
                "&7Jual ke NPC/perintah untuk &e750 PlayerPoints"
        ));
    }

    public ItemStack createCelestialCrownfish() {
        return createRareFish("celestial_crownfish", Material.PUFFERFISH, 2003, 0, List.of(
                "&7Ikan paling langka.",
                "&7Tukarkan ke NPC untuk &cPickaxe 3x3 (Blast I)&7."
        ));
    }

    private ItemStack createRareFish(String id, Material mat, int cmd, int points, List<String> lore) {
        ItemStack item = new ItemStack(mat, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(TextUtil.color(switch (id) {
                case "mythic_fin" -> "&d&lSirip Mitos";
                case "abyssal_leviathan" -> "&5&lLeviatan Jurang";
                default -> "&6&l&oIkan Mahkota Surgawi";
            }));
            meta.setCustomModelData(cmd);
            meta.addEnchant(Enchantment.UNBREAKING, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            meta.setLore(TextUtil.colorList(lore));

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(rareFishIdKey, PersistentDataType.STRING, id);
            pdc.set(fishPointsKey, PersistentDataType.INTEGER, points);
            item.setItemMeta(meta);
        }
        return item;
    }

    public ItemStack createBlastPickaxe(long configuredDays) {
        long days = Math.max(4L, configuredDays);
        long cooldownMillis = Math.max(MIN_COOLDOWN_MILLIS, days * 24L * 60L * 60L * 1000L);
        long expiryMs = System.currentTimeMillis() + cooldownMillis;

        ItemStack pickaxe = new ItemStack(Material.NETHERITE_PICKAXE, 1);
        ItemMeta meta = pickaxe.getItemMeta();
        if (meta != null) {
            String expiryText = FORMATTER.format(Instant.ofEpochMilli(expiryMs));
            meta.setDisplayName(TextUtil.color("&c&lPickaxe 3x3 &8[&6Blast I&8]"));
            meta.setCustomModelData(3001);
            meta.addEnchant(Enchantment.EFFICIENCY, 4, true);
            meta.addEnchant(Enchantment.UNBREAKING, 3, true);
            meta.addEnchant(Enchantment.FORTUNE, 2, true);
            meta.addEnchant(Enchantment.LUCK_OF_THE_SEA, 1, true);
            meta.removeEnchant(Enchantment.LUCK_OF_THE_SEA);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

            List<String> lore = new ArrayList<>();
            lore.add("&7Menambang area &f3x3 &7dengan efek &6Blast I&7.");
            lore.add("&7Akan &chancur otomatis &7jika waktu habis.");
            lore.add("&7Expired: &e" + expiryText);
            meta.setLore(TextUtil.colorList(lore));

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(blastLevelKey, PersistentDataType.INTEGER, 1);
            pdc.set(expiryEpochKey, PersistentDataType.LONG, expiryMs);
            pickaxe.setItemMeta(meta);
        }
        return pickaxe;
    }

    public boolean isExpiredBlastPickaxe(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return false;
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        Integer blastLevel = pdc.get(blastLevelKey, PersistentDataType.INTEGER);
        Long expiryMs = pdc.get(expiryEpochKey, PersistentDataType.LONG);
        if (blastLevel == null || blastLevel < 1 || expiryMs == null) return false;
        return System.currentTimeMillis() >= expiryMs;
    }

    public int getBlastLevel(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return 0;
        Integer lvl = item.getItemMeta().getPersistentDataContainer().get(blastLevelKey, PersistentDataType.INTEGER);
        return lvl != null ? lvl : 0;
    }

    public String getRareFishId(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer().get(rareFishIdKey, PersistentDataType.STRING);
    }

    public int getFishPoints(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return 0;
        Integer pts = item.getItemMeta().getPersistentDataContainer().get(fishPointsKey, PersistentDataType.INTEGER);
        return pts != null ? pts : 0;
    }
}
