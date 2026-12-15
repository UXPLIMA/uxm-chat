package com.uxplima.chat.discord;

import java.util.Optional;

import org.bukkit.plugin.java.JavaPlugin;

import com.uxplima.chat.api.UxmChat;
import com.uxplima.uxmlib.config.HoconConfig;

public final class DiscordPlugin extends JavaPlugin {

    private Optional<Webhooks> webhooks = Optional.empty();
    private Optional<DiscordBot> bot = Optional.empty();

    @Override
    public void onEnable() {
        Optional<UxmChat> chat = UxmChat.get();
        if (chat.isEmpty()) {
            getSLF4JLogger().error("uxmChat is not running; the Discord add-on stays off.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        if (!getDataFolder().toPath().resolve("discord.conf").toFile().isFile()) {
            saveResource("discord.conf", false);
        }
        DiscordSettings settings =
                DiscordSettings.read(HoconConfig.load(getDataFolder().toPath().resolve("discord.conf")));
        Webhooks posting = new Webhooks(getSLF4JLogger());
        webhooks = Optional.of(posting);
        if (!settings.token().isBlank()) {
            try {
                bot = Optional.of(new DiscordBot(settings, chat.get(), getSLF4JLogger()));
            } catch (RuntimeException refused) {
                getSLF4JLogger().error("The Discord bot could not log in: {}", refused.getMessage());
            }
        } else {
            getSLF4JLogger().info("No bot token in discord.conf: posting by webhook only, nothing comes back.");
        }
        getServer().getPluginManager().registerEvents(new GameToDiscord(settings, posting, bot), this);
    }

    @Override
    public void onDisable() {
        bot.ifPresent(DiscordBot::close);
        bot = Optional.empty();
        webhooks.ifPresent(Webhooks::close);
        webhooks = Optional.empty();
    }
}
