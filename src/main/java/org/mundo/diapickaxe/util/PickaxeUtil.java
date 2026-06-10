package org.mundo.diapickaxe.util;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.mundo.diapickaxe.Main;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.meta.Damageable;
import java.util.ArrayList;
import java.util.List;

import java.util.ArrayList;
import java.util.List;

public class PickaxeUtil {

    private final Main plugin;
    private final NamespacedKey key3x3;

    public PickaxeUtil(Main plugin) {
        this.plugin = plugin;
        this.key3x3 = new NamespacedKey(plugin, "three_by_three");
    }

    public ItemStack set3x3(ItemStack item) {
        if (item == null) return null;

        ItemMeta meta = item.getItemMeta();

        meta.getPersistentDataContainer().set(key3x3, PersistentDataType.INTEGER, 1);

        List<String> lore = meta.hasLore() ? meta.getLore() : new ArrayList<>();
        if (lore == null) lore = new ArrayList<>();

        lore.add(plugin.color("&b[특수능력] &f3x3 채굴"));
        meta.setLore(lore);

        item.setItemMeta(meta);
        return item;
    }

    public boolean is3x3Pickaxe(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return false;

        ItemMeta meta = item.getItemMeta();

        return meta.getPersistentDataContainer().has(key3x3, PersistentDataType.INTEGER);
    }

    public ItemStack createMax3x3Pickaxe() {
        ItemStack item = new ItemStack(Material.DIAMOND_PICKAXE);

        item.addUnsafeEnchantment(Enchantment.EFFICIENCY, 25);
        item.addUnsafeEnchantment(Enchantment.FORTUNE, 25);
        item.addUnsafeEnchantment(Enchantment.UNBREAKING, 25);

        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(plugin.color("&b3x3 광산 곡괭이"));
        item.setItemMeta(meta);

        item = set3x3(item);

        updateLore(item);

        return item;
    }

    public void updateLore(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return;

        ItemMeta meta = item.getItemMeta();

        int eff = item.getEnchantmentLevel(Enchantment.EFFICIENCY);
        int fortune = item.getEnchantmentLevel(Enchantment.FORTUNE);
        int unbreaking = item.getEnchantmentLevel(Enchantment.UNBREAKING);

        meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);

        List<String> lore = new ArrayList<>();
        lore.add(plugin.color("&8광산 강화 곡괭이"));
        lore.add("");
        lore.add(plugin.color("&b효율 강화 &f" + eff + "강"));
        lore.add(plugin.color("&7- 5강 초과부터 채굴 가속 효과가 적용됩니다."));
        lore.add(plugin.color("&7- 현재 추가 채굴 속도: &e+" + Math.max(0, eff - 5)));
        lore.add("");
        lore.add(plugin.color("&a행운 강화 &f" + fortune + "강"));
        lore.add(plugin.color("&7- 3강 초과부터 광물 추가 드랍률이 증가합니다."));
        lore.add(plugin.color("&7- 현재 추가 행운 보정: &e+" + Math.max(0, fortune - 3)));
        lore.add("");
        lore.add(plugin.color("&e내구성 강화 &f" + unbreaking + "강"));
        lore.add(plugin.color("&7- 3강 초과부터 내구도 소모 확률이 감소합니다."));
        lore.add(plugin.color("&7- 현재 내구 보호 보정: &e+" + Math.max(0, unbreaking - 3)));

        if (is3x3Pickaxe(item)) {
            lore.add("");
            lore.add(plugin.color("&b[특수능력] &f3x3 광역 채굴"));
        }

        meta.setLore(lore);
        item.setItemMeta(meta);
    }
}