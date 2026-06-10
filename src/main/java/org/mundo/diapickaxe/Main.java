package org.mundo.diapickaxe;

import org.bukkit.ChatColor;
import org.bukkit.command.PluginCommand;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.mundo.diapickaxe.command.PickaxeCommand;
import org.mundo.diapickaxe.listener.EnhanceGuiListener;
import org.mundo.diapickaxe.listener.MiningListener;
import org.mundo.diapickaxe.util.PickaxeUtil;

public class Main extends JavaPlugin {

    private PickaxeUtil pickaxeUtil;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        pickaxeUtil = new PickaxeUtil(this);

        PluginCommand cmd = getCommand("곡괭이");
        if (cmd != null) {
            cmd.setExecutor(new PickaxeCommand(this));
        }

        getServer().getPluginManager().registerEvents(new EnhanceGuiListener(this), this);
        getServer().getPluginManager().registerEvents(new MiningListener(this), this);

        startEfficiencyBoostTask();

        getLogger().info("DiaPickaxeCore enabled.");
    }

    private void startEfficiencyBoostTask() {
        getServer().getScheduler().runTaskTimer(this, () -> {
            for (Player player : getServer().getOnlinePlayers()) {
                ItemStack item = player.getInventory().getItemInMainHand();

                if (item == null) continue;

                int efficiency = item.getEnchantmentLevel(Enchantment.EFFICIENCY);

                if (efficiency <= 5) continue;

                int amplifier = Math.min(4, (efficiency - 6) / 4);

                player.addPotionEffect(
                        new PotionEffect(
                                PotionEffectType.HASTE,
                                40,
                                amplifier,
                                true,
                                false,
                                false
                        )
                );
            }
        }, 20L, 20L);
    }

    public PickaxeUtil getPickaxeUtil() {
        return pickaxeUtil;
    }

    public String color(String text) {
        if (text == null) return "";
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    public String prefix() {
        return color(getConfig().getString("prefix", "&b[DiaPickaxe] &f"));
    }
}