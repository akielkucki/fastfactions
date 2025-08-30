
package com.obsydian.fastFactions.listeners;

import com.obsydian.fastFactions.FastFactions;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Collection;

public class BreakListeners implements Listener {
    // Configurable multiplier for resource drops
    private static final double DROP_MULTIPLIER = 2.0;

    private final FastFactions plugin;

    public BreakListeners(FastFactions plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        if (event.isCancelled()) {
            return;
        }

        Player player = event.getPlayer();
        Block block = event.getBlock();

        // Get the original drops from the block
        Collection<ItemStack> drops = block.getDrops(player.getInventory().getItemInMainHand());

        if (!drops.isEmpty()) {
            // Cancel the event to prevent normal drops
            event.setDropItems(false);

            // Multiply the drops and give them to the player
            for (ItemStack drop : drops) {
                if (drop != null && drop.getType() != Material.AIR) {
                    // Calculate the multiplied amount
                    int originalAmount = drop.getAmount();
                    int multipliedAmount = (int) Math.ceil(originalAmount * DROP_MULTIPLIER);

                    // Create new itemstack with multiplied amount
                    ItemStack multipliedDrop = drop.clone();
                    multipliedDrop.setAmount(multipliedAmount);

                    // Drop the multiplied items at the block location
                    block.getWorld().dropItemNaturally(block.getLocation(), multipliedDrop);
                }
            }
        }
    }
}