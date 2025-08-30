package com.obsydian.fastFactions.listeners;

import com.obsydian.fastFactions.FastFactions;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class BlockHealthListeners implements Listener {

    // Health multiplier for player-placed blocks
    private static final double HEALTH_MULTIPLIER = 3.0;

    // Explosion damage multiplier (how much health explosions remove)
    private static final double EXPLOSION_DAMAGE_MULTIPLIER = Math.ceil((Math.random()*12)+10);

    // Base time multiplier to convert hardness to break time
    private static final double BASE_BREAK_TIME_MULTIPLIER = 30.0;

    private final FastFactions plugin;

    // Cache for material break speeds (based on hardness)
    private final Map<Material, Double> materialBreakSpeedCache = new ConcurrentHashMap<>();

    // Track player-placed blocks and their health
    private final Map<Location, Double> playerPlacedBlocks = new ConcurrentHashMap<>();

    // Track blocks currently being broken and their accumulated damage
    private final Map<Location, Double> blockDamage = new ConcurrentHashMap<>();

    public BlockHealthListeners(FastFactions plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (event.isCancelled()) {
            return;
        }

        Block block = event.getBlockPlaced();
        Material material = block.getType();
        Location loc = block.getLocation();

        // Calculate and set block health based on hardness
        double baseBreakTime = getOrCacheBreakSpeed(material);
        double blockHealth = baseBreakTime * HEALTH_MULTIPLIER;

        // Store the player-placed block with its health
        playerPlacedBlocks.put(loc, blockHealth);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerBreakSpeed(BlockBreakEvent event) {
        Block block = event.getBlock();
        Material material = block.getType();
        Location loc = block.getLocation();

        // Check if this is a player-placed block with health
        if (isPlayerPlacedBlock(loc)) {
            Double currentHealth = playerPlacedBlocks.get(loc);
            if (currentHealth != null && currentHealth > 0) {
                Player player = event.getPlayer();
                ItemStack tool = player.getInventory().getItemInMainHand();

                // Calculate damage based on tool type
                double toolDamage = getToolDamage(tool);

                // Update block damage
                double currentDamage = blockDamage.getOrDefault(loc, 0.0);
                currentDamage += toolDamage;

                // Get the original max health for percentage calculation
                double maxHealth = getOrCacheBreakSpeed(material) * HEALTH_MULTIPLIER;

                // Check if block should break
                if (currentDamage >= currentHealth) {
                    // Block is broken, remove from tracking
                    blockDamage.remove(loc);
                    playerPlacedBlocks.remove(loc);
                    // Let the break continue normally
                } else {
                    // Block still has health, prevent breaking and track damage
                    blockDamage.put(loc, currentDamage);
                    event.setCancelled(true);

                    // Update the remaining health
                    double remainingHealth = currentHealth - toolDamage;
                    playerPlacedBlocks.put(loc, Math.max(0, remainingHealth));

                    // Visual feedback
                    double healthPercentage = Math.max(0, remainingHealth) / maxHealth;
                    String toolName = getToolTierName(tool);
                    player.sendActionBar(Component.text(String.format("Block Health: %.1f%% (%.1f/%.1f) | Tool: %s (%.0f dmg)",
                            healthPercentage * 100, Math.max(0, remainingHealth), maxHealth, toolName, toolDamage)));
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Location loc = block.getLocation();

        // Clean up tracking data
        blockDamage.remove(loc);
        playerPlacedBlocks.remove(loc);
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (event.isCancelled()) {
            return;
        }

        handleExplosion(event.blockList());
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onBlockExplode(BlockExplodeEvent event) {
        if (event.isCancelled()) {
            return;
        }

        handleExplosion(event.blockList());
    }

    private void handleExplosion(java.util.List<Block> blocks) {
        Iterator<Block> iterator = blocks.iterator();

        while (iterator.hasNext()) {
            Block block = iterator.next();
            Location loc = block.getLocation();

            if (isPlayerPlacedBlock(loc)) {
                Double currentHealth = playerPlacedBlocks.get(loc);

                if (currentHealth != null && currentHealth > 0) {
                    // Calculate explosion damage based on original block health
                    double maxHealth = getOrCacheBreakSpeed(block.getType()) * HEALTH_MULTIPLIER;
                    double explosionDamage = EXPLOSION_DAMAGE_MULTIPLIER;

                    double existingDamage = blockDamage.getOrDefault(loc, 0.0);
                    double totalDamage = existingDamage + explosionDamage;

                    println("Current health: " + currentHealth);
                    println("Existing damage: " + existingDamage);
                    println("Total damage: " + totalDamage);

                    if (totalDamage >= currentHealth) {
                        // Block is destroyed by explosion
                        blockDamage.remove(loc);
                        playerPlacedBlocks.remove(loc);
                        // Let the explosion destroy the block normally
                    } else {
                        // Block survives explosion but takes damage
                        double remainingHealth = currentHealth - explosionDamage;
                        blockDamage.put(loc, totalDamage);
                        playerPlacedBlocks.put(loc, Math.max(0, remainingHealth));

                        // Remove from explosion list so it doesn't get destroyed
                        iterator.remove();
                    }
                }
            }
        }
    }

    /**
     * Get damage multiplier based on tool type
     */
    private double getToolDamage(ItemStack tool) {
        if (tool == null || tool.getType() == Material.AIR) {
            return 1.0; // Hand/bare fist damage
        }

        Material toolType = tool.getType();
        String toolName = toolType.name();

        // Netherite tools - 10 damage
        if (toolName.startsWith("NETHERITE_")) {
            return 10.0;
        }

        // Diamond tools - 5 damage
        if (toolName.startsWith("DIAMOND_")) {
            return 5.0;
        }

        // Iron tools - 3 damage
        if (toolName.startsWith("IRON_")) {
            return 3.0;
        }

        // Stone tools - 2 damage
        if (toolName.startsWith("STONE_")) {
            return 2.0;
        }

        // Wood tools - 1 damage
        if (toolName.startsWith("WOODEN_")) {
            return 1.0;
        }

        // Golden tools - treat as wood tier for damage
        if (toolName.startsWith("GOLDEN_")) {
            return 1.0;
        }

        // Default to hand damage for any other item
        return 1.0;
    }

    /**
     * Get tool tier name for display purposes
     */
    private String getToolTierName(ItemStack tool) {
        if (tool == null || tool.getType() == Material.AIR) {
            return "Hand";
        }

        String toolName = tool.getType().name();

        if (toolName.startsWith("NETHERITE_")) return "Netherite";
        if (toolName.startsWith("DIAMOND_")) return "Diamond";
        if (toolName.startsWith("IRON_")) return "Iron";
        if (toolName.startsWith("STONE_")) return "Stone";
        if (toolName.startsWith("WOODEN_")) return "Wood";
        if (toolName.startsWith("GOLDEN_")) return "Gold";

        return "Hand";
    }

    void println(String message) {
        Bukkit.broadcast(Component.text(message));
    }

    private boolean isPlayerPlacedBlock(Location location) {
        return playerPlacedBlocks.containsKey(location);
    }

    private double getOrCacheBreakSpeed(Material material) {
        return materialBreakSpeedCache.computeIfAbsent(material, mat -> {
            // Use actual block hardness from Minecraft
            float hardness = mat.getHardness();

            if (hardness < 0) {
                // Unbreakable blocks (like bedrock)
                return 1000.0;
            } else if (hardness == 0) {
                // Instantly breakable blocks (like air, flowers, etc.)
                return 1.0;
            } else {
                // Convert hardness to break time
                // Higher hardness = longer break time = more health
                return hardness * BASE_BREAK_TIME_MULTIPLIER;
            }
        });
    }

    // Cleanup method to remove stale damage tracking
    public void cleanupDamageTracking() {
        // Remove damage tracking for blocks that are no longer player-placed
        blockDamage.entrySet().removeIf(entry -> {
            Location loc = entry.getKey();
            return !isPlayerPlacedBlock(loc);
        });

        // Clean up player-placed blocks that no longer exist
        playerPlacedBlocks.entrySet().removeIf(entry -> {
            Location loc = entry.getKey();
            Block block = loc.getBlock();
            return block.getType().isAir();
        });
    }
}