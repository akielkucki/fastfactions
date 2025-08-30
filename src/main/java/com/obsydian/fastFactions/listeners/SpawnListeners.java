package com.obsydian.fastFactions.listeners;

import com.obsydian.fastFactions.FastFactions;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class SpawnListeners implements Listener {
    FastFactions plugin;
    private ThreadLocalRandom random = ThreadLocalRandom.current();
    private Map<UUID, Boolean> playersWithElytra = new HashMap<>();

    public SpawnListeners(FastFactions plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onSpawn(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (player.hasPlayedBefore()) return;
        World world = plugin.getServer().getWorld("world");
        Location worldSpawn = world.getSpawnLocation();

        // Generate random location within 2000 blocks of spawn
        int randomX = worldSpawn.getBlockX() + random.nextInt(-2000, 2001);
        int randomZ = worldSpawn.getBlockZ() + random.nextInt(-2000, 2001);

        // Get the highest block at this location
        double highestY = Math.max(255,world.getHighestBlockYAt(randomX, randomZ));
        Location spawnLocation = new Location(world, randomX, highestY, randomZ);
        spawnLocation.add(0.5, 1, 0.5); // Center on block and add 1 block height

        // Teleport player to the location
        player.teleport(spawnLocation);

        // Give player elytra
        ItemStack elytra = new ItemStack(Material.ELYTRA);
        player.getInventory().setChestplate(elytra);

        // Give player 3 firework rockets
        ItemStack fireworks = new ItemStack(Material.FIREWORK_ROCKET, 3);
        FireworkMeta fireworkMeta = (FireworkMeta) fireworks.getItemMeta();
        fireworkMeta.setPower(1); // Set flight duration
        fireworks.setItemMeta(fireworkMeta);
        player.getInventory().addItem(fireworks);

        // Track that this player has spawn elytra
        playersWithElytra.put(player.getUniqueId(), true);
    }

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();

        // Check if player has spawn elytra and is on ground
        if (playersWithElytra.containsKey(playerId) && playersWithElytra.get(playerId)) {
            if (player.isOnGround()) {
                // Remove elytra when player lands
                if (player.getInventory().getChestplate() != null &&
                        player.getInventory().getChestplate().getType() == Material.ELYTRA) {
                    player.getInventory().setChestplate(null);
                }
                // Mark that elytra has been removed
                playersWithElytra.put(playerId, false);
            }
        }
    }
}