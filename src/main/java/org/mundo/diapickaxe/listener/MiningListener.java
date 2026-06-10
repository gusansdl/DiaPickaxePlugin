package org.mundo.diapickaxe.listener;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;
import org.mundo.diapickaxe.Main;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class MiningListener implements Listener {

    private final Main plugin;
    private final Set<UUID> breaking = new HashSet<>();

    public MiningListener(Main plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {

        Player player = event.getPlayer();

        if (breaking.contains(player.getUniqueId())) return;

        if (!plugin.getConfig().getBoolean("three-by-three-mining.enabled", true)) return;

        if (plugin.getConfig().getBoolean("three-by-three-mining.disable-in-creative", true)
                && player.getGameMode() == GameMode.CREATIVE) {
            return;
        }

        if (plugin.getConfig().getBoolean("three-by-three-mining.only-listed-worlds", true)) {
            List<String> worlds = plugin.getConfig().getStringList("three-by-three-mining.worlds");

            if (!worlds.contains(player.getWorld().getName())) {
                return;
            }
        }

        ItemStack tool = player.getInventory().getItemInMainHand();

        if (!plugin.getPickaxeUtil().is3x3Pickaxe(tool)) {
            return;
        }

        Block center = event.getBlock();

        if (!isAllowed(center.getType())) return;

        List<Block> blocks = get3x3Blocks(player, center);

        breaking.add(player.getUniqueId());

        try {
            for (Block block : blocks) {
                if (block.equals(center)) continue;
                if (!isAllowed(block.getType())) continue;

                BlockBreakEvent subEvent = new BlockBreakEvent(block, player);
                plugin.getServer().getPluginManager().callEvent(subEvent);

                if (subEvent.isCancelled()) continue;

                block.breakNaturally(tool);

                if (plugin.getConfig().getBoolean("three-by-three-mining.damage-tool", true)) {
                    tool.damage(1, player);
                }
            }
        } finally {
            breaking.remove(player.getUniqueId());
        }
    }

    private List<Block> get3x3Blocks(Player player, Block center) {
        BlockFace face = getFacing(player);

        if (face == BlockFace.UP || face == BlockFace.DOWN) {
            return List.of(
                    center.getRelative(-1, 0, -1), center.getRelative(0, 0, -1), center.getRelative(1, 0, -1),
                    center.getRelative(-1, 0, 0), center, center.getRelative(1, 0, 0),
                    center.getRelative(-1, 0, 1), center.getRelative(0, 0, 1), center.getRelative(1, 0, 1)
            );
        }

        if (face == BlockFace.NORTH || face == BlockFace.SOUTH) {
            return List.of(
                    center.getRelative(-1, 1, 0), center.getRelative(0, 1, 0), center.getRelative(1, 1, 0),
                    center.getRelative(-1, 0, 0), center, center.getRelative(1, 0, 0),
                    center.getRelative(-1, -1, 0), center.getRelative(0, -1, 0), center.getRelative(1, -1, 0)
            );
        }

        return List.of(
                center.getRelative(0, 1, -1), center.getRelative(0, 1, 0), center.getRelative(0, 1, 1),
                center.getRelative(0, 0, -1), center, center.getRelative(0, 0, 1),
                center.getRelative(0, -1, -1), center.getRelative(0, -1, 0), center.getRelative(0, -1, 1)
        );
    }

    private BlockFace getFacing(Player player) {
        float pitch = player.getLocation().getPitch();

        if (pitch > 60) return BlockFace.DOWN;
        if (pitch < -60) return BlockFace.UP;

        return player.getFacing();
    }

    private boolean isAllowed(Material material) {
        return plugin.getConfig().getStringList("allowed-blocks").contains(material.name());
    }
}