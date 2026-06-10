package org.mundo.diapickaxe.util;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.mundo.diapickaxe.Main;

public class CostUtil {

    public static int getEnhanceCost(Main plugin, int nextLevel) {
        int base = plugin.getConfig().getInt("enhance.base-cost", 3);
        int increase = plugin.getConfig().getInt("enhance.cost-increase-per-level", 1);

        return base + Math.max(0, nextLevel - 1) * increase;
    }

    public static int getSuccessRate(Main plugin, int nextLevel) {
        if (nextLevel <= 10) return plugin.getConfig().getInt("enhance.rates.6-10", 80);
        if (nextLevel <= 15) return plugin.getConfig().getInt("enhance.rates.11-15", 60);
        if (nextLevel <= 20) return plugin.getConfig().getInt("enhance.rates.16-20", 40);
        return plugin.getConfig().getInt("enhance.rates.21-25", 25);
    }

    public static boolean takeMaterial(Player player, String materialName, int amount) {
        Material material = Material.matchMaterial(materialName);

        if (material == null || amount <= 0) {
            return false;
        }

        if (!player.getInventory().containsAtLeast(new ItemStack(material), amount)) {
            return false;
        }

        player.getInventory().removeItem(new ItemStack(material, amount));
        return true;
    }
}