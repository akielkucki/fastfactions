package com.obsydian.fastFactions;

import com.obsydian.fastFactions.listeners.BlockHealthListeners;
import com.obsydian.fastFactions.listeners.BreakListeners;
import com.obsydian.fastFactions.listeners.SpawnListeners;
import org.bukkit.plugin.java.JavaPlugin;

public final class FastFactions extends JavaPlugin {

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(new SpawnListeners(this), this);
        getServer().getPluginManager().registerEvents(new BreakListeners(this), this);
        getServer().getPluginManager().registerEvents(new BlockHealthListeners(this), this);

    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }
}
