package com.obsydian.fastFactions.models;

import java.util.ArrayList;
import java.util.List;

public class Config {
    private ConfigWorld world;

    public Config(ConfigWorld world) {
        this.world = world;
    }

    public ConfigWorld getWorld() {
        return world;
    }

    public static class ConfigWorld {
        private String filename;

        public ConfigWorld(String filename) {
            this.filename = filename;
        }

        public String getFilename() {
            return filename;
        }

        public void setFilename(String filename) {
            this.filename = filename;
        }
    }
}


