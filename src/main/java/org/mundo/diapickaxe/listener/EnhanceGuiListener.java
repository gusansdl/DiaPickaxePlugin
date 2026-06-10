package org.mundo.diapickaxe.listener;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitRunnable;
import org.mundo.diapickaxe.Main;
import org.mundo.diapickaxe.util.CostUtil;
import org.mundo.diapickaxe.util.PickaxeUtil;
import org.bukkit.event.inventory.ClickType;

import java.util.*;

public class EnhanceGuiListener implements Listener {

    private final Main plugin;
    private final Random random = new Random();
    private final Map<UUID, LadderSession> ladderSessions = new HashMap<>();

    public EnhanceGuiListener(Main plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {

        if (!(event.getWhoClicked() instanceof Player player)) return;

        String title = plugin.color(plugin.getConfig().getString("gui.title", "&8곡괭이 강화"));
        if (!event.getView().getTitle().equals(title)) return;

        if (event.getClick().isShiftClick() || event.getClick() == ClickType.NUMBER_KEY) {
            event.setCancelled(true);
            return;
        }

        UUID uuid = player.getUniqueId();

        if (ladderSessions.containsKey(uuid)) {
            event.setCancelled(true);

            LadderSession session = ladderSessions.get(uuid);

            if (session.running) {
                player.sendMessage(plugin.prefix() + plugin.color("&c이미 사다리타기가 진행 중입니다."));
                return;
            }

            int rawSlot = event.getRawSlot();

            for (int i = 0; i < session.columns.length; i++) {
                if (rawSlot == session.columns[i]) {
                    startLadderAnimation(player, session, i);
                    return;
                }
            }

            return;
        }

        int pickaxeSlot = plugin.getConfig().getInt("gui.pickaxe-slot", 22);
        int efficiencySlot = plugin.getConfig().getInt("gui.efficiency-slot", 30);
        int fortuneSlot = plugin.getConfig().getInt("gui.fortune-slot", 31);
        int unbreakingSlot = plugin.getConfig().getInt("gui.unbreaking-slot", 32);
        int upgrade3x3Slot = plugin.getConfig().getInt("gui.upgrade-3x3-slot", 49);

        int rawSlot = event.getRawSlot();

        if (rawSlot < event.getView().getTopInventory().getSize()) {
            if (rawSlot != pickaxeSlot) {
                event.setCancelled(true);
            }
        }

        if (rawSlot == efficiencySlot) {
            prepareLadderGame(player, event.getView().getTopInventory(), Enchantment.EFFICIENCY, "efficiency", "효율");
        } else if (rawSlot == fortuneSlot) {
            prepareLadderGame(player, event.getView().getTopInventory(), Enchantment.FORTUNE, "fortune", "행운");
        } else if (rawSlot == unbreakingSlot) {
            prepareLadderGame(player, event.getView().getTopInventory(), Enchantment.UNBREAKING, "unbreaking", "내구성");
        } else if (rawSlot == upgrade3x3Slot) {
            upgrade3x3(player, event.getView().getTopInventory());
        }
    }

    private void prepareLadderGame(Player player, Inventory inv, Enchantment enchantment, String configKey, String displayName) {

        int pickaxeSlot = plugin.getConfig().getInt("gui.pickaxe-slot", 22);
        ItemStack item = inv.getItem(pickaxeSlot);

        if (!isPickaxe(item)) {
            player.sendMessage(plugin.prefix() + plugin.color("&c가운데 슬롯에 곡괭이를 넣어주세요."));
            return;
        }

        int current = item.getEnchantmentLevel(enchantment);
        int vanillaMax = plugin.getConfig().getInt("vanilla-max." + configKey);
        int max = plugin.getConfig().getInt("max-level." + configKey, 25);

        if (current < vanillaMax) {
            player.sendMessage(plugin.prefix() + plugin.color("&c" + displayName + "은 먼저 바닐라 최대치까지 인챈트해야 합니다. 현재: " + current + "/" + vanillaMax));
            return;
        }

        if (current >= max) {
            player.sendMessage(plugin.prefix() + plugin.color("&c이미 최대 강화입니다."));
            return;
        }

        int next = current + 1;

        if (next < 4) {
            player.sendMessage(plugin.prefix() + plugin.color("&c사다리 강화는 기본 강화 이후부터 가능합니다."));
            return;
        }

        int cost = getLadderCost(next);

        if (!CostUtil.takeMaterial(player, "DIAMOND", cost)) {
            player.sendMessage(plugin.prefix() + plugin.color("&c강화 재료가 부족합니다. 필요: 다이아 " + cost + "개"));
            return;
        }

        List<LadderResult> results = getLadderResults(next);
        Collections.shuffle(results);

        int[] columns = getColumns(results.size());
        boolean[][] bridges = createRandomBridges(results.size());

        ItemStack savedPickaxe = item.clone();
        inv.setItem(pickaxeSlot, null);

        LadderSession session = new LadderSession(
                inv,
                savedPickaxe,
                enchantment,
                displayName,
                current,
                next,
                vanillaMax,
                results,
                columns,
                bridges
        );

        ladderSessions.put(player.getUniqueId(), session);

        drawLadderBase(inv, session);

        player.sendMessage(plugin.prefix() + plugin.color("&e1~" + results.size() + "번 줄 중 하나를 선택해주세요!"));
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 1.2f);
    }

    private void startLadderAnimation(Player player, LadderSession session, int startIndex) {

        session.running = true;

        List<Integer> path = createLadderPath(session, startIndex);

        new BukkitRunnable() {

            int index = 0;
            int lastSlot = -1;

            @Override
            public void run() {

                if (!player.isOnline()) {
                    finishByClose(player);
                    cancel();
                    return;
                }

                if (!ladderSessions.containsKey(player.getUniqueId())) {
                    cancel();
                    return;
                }

                if (lastSlot != -1) {
                    restoreLadderSlot(session.inventory, session, lastSlot);
                }

                if (index >= path.size()) {
                    int finalSlot = path.get(path.size() - 1);
                    int finalColIndex = getResultIndexByBottomSlot(session, finalSlot);

                    LadderResult result = session.results.get(finalColIndex);
                    session.inventory.setItem(finalSlot, getResultItem(result, true));

                    applyLadderResult(player, session, result);

                    cancel();
                    return;
                }

                int slot = path.get(index);
                session.inventory.setItem(slot, item(Material.LIME_STAINED_GLASS_PANE, "&a진행 중"));

                lastSlot = slot;
                index++;

                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HAT, 0.6f, 1.6f);
            }

        }.runTaskTimer(plugin, 0L, 3L);
    }

    private List<Integer> createLadderPath(LadderSession session, int startIndex) {

        List<Integer> path = new ArrayList<>();

        int colIndex = startIndex;
        int col = getSlotColumn(session.columns[colIndex]);

        path.add(session.columns[colIndex]);

        for (int row = 1; row <= 5; row++) {

            int verticalSlot = row * 9 + col;
            path.add(verticalSlot);

            if (row >= 1 && row <= 4) {

                int bridgeRow = row - 1;

                if (colIndex > 0 && session.bridges[bridgeRow][colIndex - 1]) {

                    int nextCol = getSlotColumn(session.columns[colIndex - 1]);

                    for (int c = col - 1; c >= nextCol; c--) {
                        path.add(row * 9 + c);
                    }

                    colIndex--;
                    col = nextCol;

                } else if (colIndex < session.results.size() - 1 && session.bridges[bridgeRow][colIndex]) {

                    int nextCol = getSlotColumn(session.columns[colIndex + 1]);

                    for (int c = col + 1; c <= nextCol; c++) {
                        path.add(row * 9 + c);
                    }

                    colIndex++;
                    col = nextCol;
                }
            }
        }

        return path;
    }

    private int getResultIndexByBottomSlot(LadderSession session, int bottomSlot) {

        int col = bottomSlot % 9;

        for (int i = 0; i < session.columns.length; i++) {
            if (getSlotColumn(session.columns[i]) == col) {
                return i;
            }
        }

        return 0;
    }

    private void restoreLadderSlot(Inventory inv, LadderSession session, int slot) {

        int row = slot / 9;
        int col = slot % 9;

        if (row == 0) {
            for (int i = 0; i < session.columns.length; i++) {
                if (session.columns[i] == slot) {
                    inv.setItem(slot, item(Material.YELLOW_STAINED_GLASS_PANE, "&e" + (i + 1) + "번 줄 선택"));
                    return;
                }
            }
        }

        if (row >= 1 && row <= 4) {
            inv.setItem(slot, item(Material.WHITE_STAINED_GLASS_PANE, " "));
            return;
        }

        if (row == 5) {
            for (int i = 0; i < session.columns.length; i++) {
                if (getSlotColumn(session.columns[i]) == col) {
                    inv.setItem(slot, getResultItem(session.results.get(i), false));
                    return;
                }
            }
        }

        inv.setItem(slot, item(Material.GRAY_STAINED_GLASS_PANE, " "));
    }

    private void applyLadderResult(Player player, LadderSession session, LadderResult result) {

        ItemStack item = session.pickaxe;

        if (result == LadderResult.SUCCESS) {
            item.addUnsafeEnchantment(session.enchantment, session.next);
            plugin.getPickaxeUtil().updateLore(item);

            player.sendMessage(plugin.prefix() + plugin.color(
                    "&a" + session.displayName + " 강화 성공! &f" + session.current + " → &e" + session.next
            ));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1.2f);

        } else if (result == LadderResult.DOWN) {
            int down = Math.max(session.vanillaMax, session.current - 1);
            item.addUnsafeEnchantment(session.enchantment, down);
            plugin.getPickaxeUtil().updateLore(item);

            player.sendMessage(plugin.prefix() + plugin.color(
                    "&c강화 하락... &f" + session.current + " → &e" + down
            ));
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 1f, 0.8f);

        } else {
            player.sendMessage(plugin.prefix() + plugin.color(
                    "&c강화 실패... 수치는 유지됩니다."
            ));
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 1f, 1f);
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            ladderSessions.remove(player.getUniqueId());
            redrawEnhanceGui(session.inventory, item);
        }, 30L);
    }

    private void drawLadderBase(Inventory inv, LadderSession session) {

        inv.clear();

        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, item(Material.GRAY_STAINED_GLASS_PANE, " "));
        }

        int count = session.results.size();

        for (int i = 0; i < count; i++) {
            int topSlot = session.columns[i];

            inv.setItem(topSlot, item(Material.YELLOW_STAINED_GLASS_PANE, "&e" + (i + 1) + "번 줄 선택"));

            for (int row = 1; row <= 4; row++) {
                int slot = row * 9 + getSlotColumn(session.columns[i]);
                inv.setItem(slot, item(Material.WHITE_STAINED_GLASS_PANE, " "));
            }

            int bottomSlot = 45 + getSlotColumn(session.columns[i]);
            inv.setItem(bottomSlot, getResultItem(session.results.get(i), false));
        }

        for (int row = 1; row <= 4; row++) {
            for (int i = 0; i < count - 1; i++) {
                if (!session.bridges[row - 1][i]) continue;

                int col1 = getSlotColumn(session.columns[i]);
                int col2 = getSlotColumn(session.columns[i + 1]);

                for (int col = Math.min(col1, col2); col <= Math.max(col1, col2); col++) {
                    int slot = row * 9 + col;
                    inv.setItem(slot, item(Material.WHITE_STAINED_GLASS_PANE, " "));
                }
            }
        }
    }

    private ItemStack getResultItem(LadderResult result, boolean selected) {

        if (result == LadderResult.SUCCESS) {
            return item(Material.EMERALD_BLOCK, selected ? "&a★ 성공 도착!" : "&a성공");
        }

        if (result == LadderResult.FAIL) {
            return item(Material.REDSTONE_BLOCK, selected ? "&c★ 실패 도착!" : "&c실패");
        }

        return item(Material.ANVIL, selected ? "&4★ 하락 도착!" : "&4하락");
    }

    private void redrawEnhanceGui(Inventory inv, ItemStack pickaxe) {

        inv.clear();

        int pickaxeSlot = plugin.getConfig().getInt("gui.pickaxe-slot", 22);

        inv.setItem(pickaxeSlot, pickaxe);

        inv.setItem(plugin.getConfig().getInt("gui.efficiency-slot", 30),
                button(Material.DIAMOND, "&b효율 강화", "&7효율 V 이후부터 25까지 강화합니다."));

        inv.setItem(plugin.getConfig().getInt("gui.fortune-slot", 31),
                button(Material.EMERALD, "&a행운 강화", "&7행운 III 이후부터 25까지 강화합니다."));

        inv.setItem(plugin.getConfig().getInt("gui.unbreaking-slot", 32),
                button(Material.ANVIL, "&e내구성 강화", "&7내구성 III 이후부터 25까지 강화합니다."));

        inv.setItem(plugin.getConfig().getInt("gui.upgrade-3x3-slot", 49),
                button(Material.NETHERITE_PICKAXE, "&c3x3 승급", "&7효율25 / 행운25 / 내구25 필요"));
    }

    private List<LadderResult> getLadderResults(int nextLevel) {

        if (nextLevel >= 4 && nextLevel <= 10) {
            return new ArrayList<>(Arrays.asList(
                    LadderResult.SUCCESS,
                    LadderResult.SUCCESS,
                    LadderResult.SUCCESS,
                    LadderResult.FAIL,
                    LadderResult.DOWN
            ));
        }

        if (nextLevel >= 11 && nextLevel <= 16) {
            return new ArrayList<>(Arrays.asList(
                    LadderResult.SUCCESS,
                    LadderResult.SUCCESS,
                    LadderResult.FAIL,
                    LadderResult.DOWN
            ));
        }

        if (nextLevel >= 17 && nextLevel <= 22) {
            return new ArrayList<>(Arrays.asList(
                    LadderResult.SUCCESS,
                    LadderResult.FAIL,
                    LadderResult.DOWN
            ));
        }

        if (nextLevel >= 23 && nextLevel <= 25) {
            return new ArrayList<>(Arrays.asList(
                    LadderResult.SUCCESS,
                    LadderResult.FAIL,
                    LadderResult.FAIL,
                    LadderResult.DOWN,
                    LadderResult.DOWN
            ));
        }

        return new ArrayList<>(Collections.singletonList(LadderResult.SUCCESS));
    }

    private int getLadderCost(int nextLevel) {

        if (nextLevel >= 4 && nextLevel <= 10) return 100;
        if (nextLevel >= 11 && nextLevel <= 16) return 500;
        if (nextLevel >= 17 && nextLevel <= 22) return 1000;
        if (nextLevel >= 23 && nextLevel <= 25) return 2000;

        return 0;
    }

    private int[] getColumns(int count) {

        if (count == 3) {
            return new int[]{3, 4, 5};
        }

        if (count == 4) {
            return new int[]{2, 3, 4, 5};
        }

        return new int[]{2, 3, 4, 5, 6};
    }

    private boolean[][] createRandomBridges(int count) {

        boolean[][] bridges = new boolean[4][Math.max(1, count - 1)];

        for (int row = 0; row < 4; row++) {
            for (int i = 0; i < count - 1; i++) {

                if (random.nextBoolean()) {
                    if (i > 0 && bridges[row][i - 1]) continue;
                    bridges[row][i] = true;
                }
            }
        }

        return bridges;
    }

    private int getSlotColumn(int slot) {
        return slot % 9;
    }

    private ItemStack button(Material material, String name, String loreLine) {

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(plugin.color(name));

            List<String> lore = new ArrayList<>();
            lore.add(plugin.color(loreLine));
            meta.setLore(lore);

            item.setItemMeta(meta);
        }

        return item;
    }

    private ItemStack item(Material material, String name) {

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(plugin.color(name));
            item.setItemMeta(meta);
        }

        return item;
    }

    private void upgrade3x3(Player player, Inventory inv) {

        int pickaxeSlot = plugin.getConfig().getInt("gui.pickaxe-slot", 22);
        ItemStack item = inv.getItem(pickaxeSlot);

        if (!isPickaxe(item)) {
            player.sendMessage(plugin.prefix() + plugin.color("&c가운데 슬롯에 곡괭이를 넣어주세요."));
            return;
        }

        PickaxeUtil util = plugin.getPickaxeUtil();

        if (util.is3x3Pickaxe(item)) {
            player.sendMessage(plugin.prefix() + plugin.color("&c이미 3x3 곡괭이입니다."));
            return;
        }

        int efficiency = item.getEnchantmentLevel(Enchantment.EFFICIENCY);
        int fortune = item.getEnchantmentLevel(Enchantment.FORTUNE);
        int unbreaking = item.getEnchantmentLevel(Enchantment.UNBREAKING);

        if (efficiency < 25 || fortune < 25 || unbreaking < 25) {
            player.sendMessage(plugin.prefix() + plugin.color("&c효율25 / 행운25 / 내구25가 필요합니다."));
            return;
        }

        int cost = plugin.getConfig().getInt("three-by-three-upgrade.cost-amount", 10);
        String material = plugin.getConfig().getString("three-by-three-upgrade.cost-material", "DIAMOND_BLOCK");

        if (!CostUtil.takeMaterial(player, material, cost)) {
            player.sendMessage(plugin.prefix() + plugin.color("&c3x3 승급 재료가 부족합니다."));
            return;
        }

        int rate = plugin.getConfig().getInt("three-by-three-upgrade.success-rate", 30);

        if (random.nextInt(100) < rate) {
            ItemStack upgraded = util.set3x3(item);
            inv.setItem(pickaxeSlot, upgraded);
            plugin.getPickaxeUtil().updateLore(upgraded);
            player.sendMessage(plugin.prefix() + plugin.color("&a3x3 승급 성공!"));
            player.playSound(player.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1f, 1f);
        } else {
            player.sendMessage(plugin.prefix() + plugin.color("&c3x3 승급 실패..."));
            player.playSound(player.getLocation(), Sound.BLOCK_ANVIL_LAND, 1f, 0.8f);
        }
    }

    private boolean isPickaxe(ItemStack item) {

        if (item == null) return false;

        Material type = item.getType();

        return type == Material.WOODEN_PICKAXE
                || type == Material.STONE_PICKAXE
                || type == Material.IRON_PICKAXE
                || type == Material.GOLDEN_PICKAXE
                || type == Material.DIAMOND_PICKAXE
                || type == Material.NETHERITE_PICKAXE;
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {

        String title = plugin.color(plugin.getConfig().getString("gui.title", "&8곡괭이 강화"));

        if (!event.getView().getTitle().equals(title)) return;

        event.setCancelled(true);
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {

        String title = plugin.color(plugin.getConfig().getString("gui.title", "&8곡괭이 강화"));

        if (!event.getView().getTitle().equals(title)) return;

        UUID uuid = event.getPlayer().getUniqueId();

        if (ladderSessions.containsKey(uuid)) {
            LadderSession session = ladderSessions.remove(uuid);

            HashMap<Integer, ItemStack> leftover = event.getPlayer().getInventory().addItem(session.pickaxe);

            for (ItemStack left : leftover.values()) {
                event.getPlayer().getWorld().dropItemNaturally(event.getPlayer().getLocation(), left);
            }

            return;
        }

        int pickaxeSlot = plugin.getConfig().getInt("gui.pickaxe-slot", 22);
        ItemStack item = event.getInventory().getItem(pickaxeSlot);

        if (item != null && item.getType() != Material.AIR) {
            HashMap<Integer, ItemStack> leftover =
                    event.getPlayer().getInventory().addItem(item);

            for (ItemStack left : leftover.values()) {
                event.getPlayer().getWorld().dropItemNaturally(event.getPlayer().getLocation(), left);
            }

            event.getInventory().setItem(pickaxeSlot, null);
        }
    }

    private void finishByClose(Player player) {
        LadderSession session = ladderSessions.remove(player.getUniqueId());

        if (session == null) return;

        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(session.pickaxe);

        for (ItemStack left : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), left);
        }
    }

    private enum LadderResult {
        SUCCESS,
        FAIL,
        DOWN
    }

    private static class LadderSession {

        private final Inventory inventory;
        private final ItemStack pickaxe;
        private final Enchantment enchantment;
        private final String displayName;
        private final int current;
        private final int next;
        private final int vanillaMax;
        private final List<LadderResult> results;
        private final int[] columns;
        private final boolean[][] bridges;

        private boolean running = false;

        public LadderSession(
                Inventory inventory,
                ItemStack pickaxe,
                Enchantment enchantment,
                String displayName,
                int current,
                int next,
                int vanillaMax,
                List<LadderResult> results,
                int[] columns,
                boolean[][] bridges
        ) {
            this.inventory = inventory;
            this.pickaxe = pickaxe;
            this.enchantment = enchantment;
            this.displayName = displayName;
            this.current = current;
            this.next = next;
            this.vanillaMax = vanillaMax;
            this.results = results;
            this.columns = columns;
            this.bridges = bridges;
        }
    }
}