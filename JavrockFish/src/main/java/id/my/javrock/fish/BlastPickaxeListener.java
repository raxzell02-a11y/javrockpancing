package id.my.javrock.fish;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public class BlastPickaxeListener implements Listener {

    private final ItemFactory itemFactory;
    private boolean breakingArea = false;

    public BlastPickaxeListener(Plugin plugin, ItemFactory itemFactory) {
        this.itemFactory = itemFactory;
        // Cek otomatis tiap 20 detik di semua player online, container yang terbuka, dan item drop
        Bukkit.getScheduler().runTaskTimer(plugin, this::purgeExpiredEverywhere, 200L, 400L);
    }

    public void purgeExpiredEverywhere() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            purgeExpiredInInventory(player.getInventory(), player);
            purgeExpiredInInventory(player.getEnderChest(), player);
            if (player.getOpenInventory() != null) {
                purgeExpiredInInventory(player.getOpenInventory().getTopInventory(), player);
            }
        }
        for (World world : Bukkit.getWorlds()) {
            for (Item dropped : world.getEntitiesByClass(Item.class)) {
                if (itemFactory.isExpiredBlastPickaxe(dropped.getItemStack())) {
                    dropped.remove();
                }
            }
        }
    }

    private void purgeExpiredInInventory(Inventory inv, Player notifyPlayer) {
        if (inv == null) return;
        boolean removedAny = false;
        for (int i = 0; i < inv.getSize(); i++) {
            ItemStack item = inv.getItem(i);
            if (itemFactory.isExpiredBlastPickaxe(item)) {
                inv.setItem(i, null);
                removedAny = true;
            }
        }
        if (removedAny && notifyPlayer != null) {
            notifyPlayer.sendMessage(TextUtil.color("&cMasa aktif &6Pickaxe 3x3 (Blast I) &ctelah habis dan item otomatis dihancurkan."));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();

        if (itemFactory.isExpiredBlastPickaxe(tool)) {
            player.getInventory().setItemInMainHand(null);
            player.sendMessage(TextUtil.color("&cPickaxe 3x3 kamu sudah kedaluwarsa dan hancur!"));
            event.setCancelled(true);
            return;
        }

        if (breakingArea || itemFactory.getBlastLevel(tool) < 1) return;

        Block center = event.getBlock();
        breakingArea = true;
        try {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        Block target = center.getRelative(dx, dy, dz);
                        if (target.getType().isAir() || target.getType() == Material.BEDROCK) continue;
                        if (target.getHardness() < 0) continue;

                        BlockBreakEvent subEvent = new BlockBreakEvent(target, player);
                        Bukkit.getPluginManager().callEvent(subEvent);
                        if (!subEvent.isCancelled()) {
                            target.breakNaturally(tool);
                        }
                    }
                }
            }
        } finally {
            breakingArea = false;
        }
    }

    @EventHandler
    public void onInventoryOpen(InventoryOpenEvent event) {
        if (event.getPlayer() instanceof Player player) {
            purgeExpiredInInventory(event.getInventory(), player);
            purgeExpiredInInventory(player.getInventory(), player);
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        for (BlockState state : event.getChunk().getTileEntities()) {
            if (state instanceof Container container) {
                purgeExpiredInInventory(container.getInventory(), null);
            }
        }
    }

    @EventHandler
    public void onEntityPickup(EntityPickupItemEvent event) {
        if (itemFactory.isExpiredBlastPickaxe(event.getItem().getItemStack())) {
            event.setCancelled(true);
            event.getItem().remove();
        }
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        purgeExpiredInInventory(event.getPlayer().getInventory(), event.getPlayer());
    }
}
