package id.my.javrock.fish;

import org.blackixx.playerpoints.PlayerPoints;
import org.blackixx.playerpoints.PlayerPointsAPI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

public class NpcTradeManager {

    private final ItemFactory itemFactory;
    private final PlayerPointsAPI pointsApi;
    private final long cooldownDays;

    public NpcTradeManager(ItemFactory itemFactory, long cooldownDays) {
        this.itemFactory = itemFactory;
        this.cooldownDays = Math.max(4L, cooldownDays);
        Plugin ppPlugin = Bukkit.getPluginManager().getPlugin("PlayerPoints");
        this.pointsApi = (ppPlugin instanceof PlayerPoints pp) ? pp.getAPI() : null;
    }

    public boolean sellRareFish(Player player, ItemStack handItem) {
        if (pointsApi == null) {
            player.sendMessage(TextUtil.color("&cPlugin PlayerPoints tidak terdeteksi!"));
            return false;
        }
        String fishId = itemFactory.getRareFishId(handItem);
        if (!"mythic_fin".equals(fishId) && !"abyssal_leviathan".equals(fishId)) {
            return false;
        }
        int unitPoints = itemFactory.getFishPoints(handItem);
        int amount = handItem.getAmount();
        int totalPoints = unitPoints * amount;

        handItem.setAmount(0);
        pointsApi.give(player.getUniqueId(), totalPoints);
        player.sendMessage(TextUtil.color("&aBerhasil menjual &f" + amount + "x ikan langka &adapat &e+" + totalPoints + " PlayerPoints&a!"));
        return true;
    }

    public boolean tradeCelestialCrownfishForPickaxe(Player player, ItemStack handItem) {
        String fishId = itemFactory.getRareFishId(handItem);
        if (!"celestial_crownfish".equals(fishId) || handItem.getAmount() < 1) {
            player.sendMessage(TextUtil.color("&cKamu membutuhkan &6Ikan Mahkota Surgawi &cuntuk ditukar!"));
            return false;
        }

        handItem.setAmount(handItem.getAmount() - 1);
        ItemStack pickaxe = itemFactory.createBlastPickaxe(cooldownDays);
        var overflow = player.getInventory().addItem(pickaxe);
        overflow.values().forEach(drop -> player.getWorld().dropItemNaturally(player.getLocation(), drop));

        player.sendMessage(TextUtil.color("&aBerhasil menukar &6Ikan Mahkota Surgawi &adengan &cPickaxe 3x3 (Blast I)&a! Aktif minimal &e" + cooldownDays + " hari&a."));
        return true;
    }
}
