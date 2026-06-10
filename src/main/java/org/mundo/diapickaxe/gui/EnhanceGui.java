package org.mundo.diapickaxe.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.mundo.diapickaxe.Main;

import java.util.ArrayList;
import java.util.List;

public class EnhanceGui {

    private final Main plugin;

    public EnhanceGui(Main plugin) {
        this.plugin = plugin;
    }

    public void open(Player player) {
        int size = plugin.getConfig().getInt("gui.size", 54);
        String title = plugin.color(plugin.getConfig().getString("gui.title", "&8곡괭이 강화"));

        Inventory inv = Bukkit.createInventory(null, size, title);

        inv.setItem(plugin.getConfig().getInt("gui.efficiency-slot", 30),
                button(Material.DIAMOND, "&b효율 강화", "&7효율 V 이후부터 25까지 강화합니다."));

        inv.setItem(plugin.getConfig().getInt("gui.fortune-slot", 31),
                button(Material.EMERALD, "&a행운 강화", "&7행운 III 이후부터 25까지 강화합니다."));

        inv.setItem(plugin.getConfig().getInt("gui.unbreaking-slot", 32),
                button(Material.ANVIL, "&e내구성 강화", "&7내구성 III 이후부터 25까지 강화합니다."));

        inv.setItem(plugin.getConfig().getInt("gui.upgrade-3x3-slot", 49),
                button(Material.NETHERITE_PICKAXE, "&c3x3 승급", "&7효율25 / 행운25 / 내구25 필요"));

        player.openInventory(inv);
    }

    private ItemStack button(Material material, String name, String loreLine) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(plugin.color(name));

        List<String> lore = new ArrayList<>();
        lore.add(plugin.color(loreLine));
        meta.setLore(lore);

        item.setItemMeta(meta);
        return item;
    }

    public static int getLevel(ItemStack item, Enchantment enchantment) {
        if (item == null) return 0;
        return item.getEnchantmentLevel(enchantment);
    }
}