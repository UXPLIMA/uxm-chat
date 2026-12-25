package com.uxplima.chat.bootstrap;

import org.bukkit.plugin.java.JavaPlugin;

import org.bstats.bukkit.Metrics;
import org.jspecify.annotations.Nullable;

public class ChatPlugin extends JavaPlugin {

    private static final int METRICS_ID = 36272;

    private @Nullable PluginModule module;

    @Override
    public void onEnable() {
        PluginModule wired = new PluginModule(this);
        wired.wire();
        module = wired;
        startMetrics();
    }

    @Override
    public void onDisable() {
        if (module != null) {
            module.shutdown();
            module = null;
        }
    }

    private void startMetrics() {
        if (METRICS_ID <= 0) {
            return;
        }
        new Metrics(this, METRICS_ID);
    }
}
