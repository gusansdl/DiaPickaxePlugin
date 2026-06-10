package org.mundo.diapickaxe.command;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.mundo.diapickaxe.Main;
import org.mundo.diapickaxe.gui.EnhanceGui;

public class PickaxeCommand implements CommandExecutor {

    private final Main plugin;

    public PickaxeCommand(Main plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (args.length == 0 || args[0].equalsIgnoreCase("강화")) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage("플레이어만 사용할 수 있습니다.");
                return true;
            }

            new EnhanceGui(plugin).open(player);
            return true;
        }

        if (!sender.isOp() && !sender.hasPermission("diapickaxe.admin")) {
            sender.sendMessage(plugin.prefix() + plugin.color("&c권한이 없습니다."));
            return true;
        }

        if (args[0].equalsIgnoreCase("reload")) {
            plugin.reloadConfig();
            sender.sendMessage(plugin.prefix() + plugin.color("&a리로드 완료!"));
            return true;
        }

        if (args[0].equalsIgnoreCase("지급")) {
            if (args.length < 2) {
                sender.sendMessage(plugin.prefix() + plugin.color("&c사용법: /곡괭이 지급 <플레이어>"));
                return true;
            }

            Player target = Bukkit.getPlayer(args[1]);

            if (target == null) {
                sender.sendMessage(plugin.prefix() + plugin.color("&c플레이어가 온라인이 아닙니다."));
                return true;
            }

            ItemStack pickaxe = new ItemStack(Material.DIAMOND_PICKAXE);
            pickaxe.addUnsafeEnchantment(Enchantment.EFFICIENCY, 5);
            pickaxe.addUnsafeEnchantment(Enchantment.FORTUNE, 3);
            pickaxe.addUnsafeEnchantment(Enchantment.UNBREAKING, 3);

            target.getInventory().addItem(pickaxe);
            sender.sendMessage(plugin.prefix() + plugin.color("&a강화 시작용 곡괭이를 지급했습니다."));
            return true;
        }

        if (args[0].equalsIgnoreCase("3x3지급")) {
            if (args.length < 2) {
                sender.sendMessage(plugin.prefix() + plugin.color("&c사용법: /곡괭이 3x3지급 <플레이어>"));
                return true;
            }

            Player target = Bukkit.getPlayer(args[1]);

            if (target == null) {
                sender.sendMessage(plugin.prefix() + plugin.color("&c플레이어가 온라인이 아닙니다."));
                return true;
            }

            ItemStack pickaxe = plugin.getPickaxeUtil().createMax3x3Pickaxe();
            target.getInventory().addItem(pickaxe);

            sender.sendMessage(plugin.prefix() + plugin.color("&a3x3 곡괭이를 지급했습니다."));
            return true;
        }

        sender.sendMessage(plugin.prefix() + plugin.color("&f/곡괭이 강화"));
        sender.sendMessage(plugin.prefix() + plugin.color("&f/곡괭이 지급 <플레이어>"));
        sender.sendMessage(plugin.prefix() + plugin.color("&f/곡괭이 3x3지급 <플레이어>"));
        sender.sendMessage(plugin.prefix() + plugin.color("&f/곡괭이 reload"));
        return true;
    }
}