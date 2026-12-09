package id.my.javrock.fish;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPickupItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class BlastPickaxeListener implements Listener {

    private final JavaPlugin plugin;
    private final ItemFactory itemFactory;
    private final Set<UUID> breaking3x3 = new HashSet<>();

    public BlastPickaxeListener(JavaPlugin plugin, ItemFactory itemFactory) {
        this.plugin = plugin;
        this.itemFactory = itemFactory;
    }

    public void startExpirationTask() {
        Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            long now = System.currentTimeMillis();
            for (Player player : Bukkit.getOnlinePlayers()) {
                checkAndCleanInventory(player, now);
            }
        }, 20L, 20L);
    }

    private void checkAndCleanInventory(Player player, long now) {
        PlayerInventory inv = player.getInventory();
        boolean destroyedAny = false;

        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (!itemFactory.isBlastPickaxe(item)) continue;

            itemFactory.activateBlastPickaxeIfNeeded(item);
            long expireAt = itemFactory.getBlastPickaxeExpireAt(item);
            if (expireAt > 0L && now >= expireAt) {
                inv.setItem(i, null);
                destroyedAny = true;
            } else {
                itemFactory.updateBlastPickaxeLore(item);
            }
        }

        if (destroyedAny) {
            player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("waktu aktif pickaxe blast 3x3 kamu telah habis dan item otomatis hancur!")));
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 0.8f);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        checkAndCleanInventory(event.getPlayer(), System.currentTimeMillis());
    }

    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItem(event.getNewSlot());
        if (itemFactory.isBlastPickaxe(item)) {
            itemFactory.activateBlastPickaxeIfNeeded(item);
            long expireAt = itemFactory.getBlastPickaxeExpireAt(item);
            if (expireAt > 0L && System.currentTimeMillis() >= expireAt) {
                player.getInventory().setItem(event.getNewSlot(), null);
                player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("waktu aktif pickaxe blast 3x3 kamu telah habis dan item otomatis hancur!")));
                player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 0.8f);
            }
        }
    }

    @EventHandler
    public void onEnchant(PrepareItemEnchantEvent event) {
        if (itemFactory.isBlastPickaxe(event.getItem())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onAnvil(PrepareAnvilEvent event) {
        ItemStack first = event.getInventory().getItem(0);
        ItemStack second = event.getInventory().getItem(1);
        if (itemFactory.isBlastPickaxe(first) || itemFactory.isBlastPickaxe(second)) {
            event.setResult(null);
        }
    }

    @EventHandler
    public void onGrindstoneOrSmithingClick(InventoryClickEvent event) {
        if (event.getInventory().getType().name().equals("GRINDSTONE") || event.getInventory().getType().name().equals("SMITHING")) {
            if (itemFactory.isBlastPickaxe(event.getCurrentItem()) || itemFactory.isBlastPickaxe(event.getCursor())) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();
        if (breaking3x3.contains(uuid)) return;

        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!itemFactory.isBlastPickaxe(tool)) return;

        itemFactory.activateBlastPickaxeIfNeeded(tool);
        long expireAt = itemFactory.getBlastPickaxeExpireAt(tool);
        if (expireAt > 0L && System.currentTimeMillis() >= expireAt) {
            event.setCancelled(true);
            player.getInventory().setItemInMainHand(null);
            player.sendMessage(TextUtil.parse("<red>" + TextUtil.toSmallCaps("waktu aktif pickaxe blast 3x3 kamu telah habis dan item otomatis hancur!")));
            player.playSound(player.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 0.8f);
            return;
        }

        Block center = event.getBlock();
        if (!isMineableByPickaxe(center.getType())) return;

        BlockFace facing = getPlayerPrimaryFace(player);
        breaking3x3.add(uuid);
        try {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    if (a == 0 && b == 0) continue;
                    Block target = getRelativeBlock(center, facing, a, b);
                    if (target.getType().isAir()) continue;
                    if (!isMineableByPickaxe(target.getType())) continue;
                    if (target.getType().getHardness() < 0) continue; // Skip bedrock/unbreakable
                    player.breakBlock(target);
                }
            }
        } finally {
            breaking3x3.remove(uuid);
        }
    }

    private BlockFace getPlayerPrimaryFace(Player player) {
        float pitch = player.getLocation().getPitch();
        if (pitch < -45f) return BlockFace.UP;
        if (pitch > 45f) return BlockFace.DOWN;
        return player.getFacing();
    }

    private Block getRelativeBlock(Block center, BlockFace face, int a, int b) {
        return switch (face) {
            case UP, DOWN -> center.getRelative(a, 0, b);
            case NORTH, SOUTH -> center.getRelative(a, b, 0);
            case EAST, WEST -> center.getRelative(0, b, a);
            default -> center.getRelative(a, b, 0);
        };
    }

    private boolean isMineableByPickaxe(Material mat) {
        if (!mat.isBlock() || mat.isAir() || mat == Material.WATER || mat == Material.LAVA) return false;
        if (mat == Material.BEDROCK || mat == Material.BARRIER || mat == Material.END_PORTAL_FRAME || mat == Material.COMMAND_BLOCK) {
            return false;
        }
        String name = mat.name();
        return name.contains("STONE")
                || name.contains("ORE")
                || name.contains("DEEPSLATE")
                || name.contains("NETHERRACK")
                || name.contains("BASALT")
                || name.contains("BLACKSTONE")
                || name.contains("END_STONE")
                || name.contains("BRICK")
                || name.contains("TERRACOTTA")
                || name.contains("CONCRETE")
                || name.contains("PRISMARINE")
                || name.contains("QUARTZ")
                || name.contains("SANDSTONE")
                || name.contains("OBSIDIAN")
                || name.contains("AMETHYST")
                || name.contains("COPPER")
                || name.contains("IRON")
                || name.contains("GOLD")
                || name.contains("DIAMOND")
                || name.contains("EMERALD")
                || name.contains("ANCIENT_DEBRIS")
                || name.contains("ICE")
                || name.contains("ANDESITE")
                || name.contains("DIORITE")
                || name.contains("GRANITE")
                || name.contains("TUFF")
                || name.contains("CALCITE")
                || name.contains("DRIPSTONE");
    }
}
