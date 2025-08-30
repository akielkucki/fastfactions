package com.obsydian.fastFactions.config;

import com.obsydian.fastFactions.FastFactions;
import com.obsydian.fastFactions.models.Config;

public class ConfigManager {
    private final Config worldConfig;
    public ConfigManager(FastFactions plugin) {
        plugin.saveDefaultConfig();
        worldConfig = new Config(new Config.ConfigWorld(plugin.getConfig().getString("world.filename")));
    }
    public Config getWorldConfig() {
        return worldConfig;
    }
    public String getWorldFilename() {
        return worldConfig.getWorld().getFilename();
    }
}
