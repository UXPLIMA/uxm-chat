package com.uxplima.chat.adapter.inbound.command;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.chat.adapter.outbound.PluginSettings;
import com.uxplima.chat.application.Permissions;
import com.uxplima.chat.application.message.Keys;
import com.uxplima.uxmlib.command.Sender;
import com.uxplima.uxmlib.command.annotation.PlayerNames;
import com.uxplima.uxmlib.command.annotation.SuggestUsing;
import com.uxplima.uxmlib.command.annotation.annotations.Arg;
import com.uxplima.uxmlib.command.annotation.annotations.FromConfig;
import com.uxplima.uxmlib.command.annotation.annotations.Permission;
import com.uxplima.uxmlib.command.annotation.annotations.Subcommand;
import com.uxplima.uxmlib.health.HealthCheck;
import com.uxplima.uxmlib.health.HealthReport;
import com.uxplima.uxmlib.scheduler.Scheduler;
import com.uxplima.uxmlib.text.Text;
import com.uxplima.uxmlib.text.language.LanguageChoices;
import com.uxplima.uxmlib.text.message.Messages;

@FromConfig(value = AdminCommand.KEY, fallbackName = "uxmchat", description = "Administer the plugin")
public final class AdminCommand {

    public static final String KEY = "uxmchat";

    private final PluginSettings settings;
    private final Messages messages;
    private final String version;

    private final Scheduler scheduler;
    private final Supplier<List<HealthCheck>> health;
    private final LanguageOfAnotherPlayer anotherPlayer;

    public AdminCommand(
            PluginSettings settings,
            Messages messages,
            String version,
            Scheduler scheduler,
            Supplier<List<HealthCheck>> health,
            LanguageChoices choices,
            Supplier<Optional<Locale>> forcedLanguage) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.version = Objects.requireNonNull(version, "version");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.health = Objects.requireNonNull(health, "health");
        this.anotherPlayer = new LanguageOfAnotherPlayer(
                messages,
                Objects.requireNonNull(choices, "choices"),
                Objects.requireNonNull(forcedLanguage, "forcedLanguage"));
    }

    @Subcommand("")
    @Permission(Permissions.ADMIN_VERSION)
    public void root(Sender sender) {
        messages.send(sender.bukkit(), Keys.USAGE);
    }

    @FromConfig(value = "reload", fallbackName = "reload", description = "Read the configuration and the content again")
    @Permission(Permissions.ADMIN_RELOAD)
    public void reload(Sender sender) {
        long startedAt = System.nanoTime();
        try {
            settings.reload();
        } catch (RuntimeException reloadFailed) {
            messages.send(sender.bukkit(), Keys.RELOAD_FAILED);
            throw reloadFailed;
        }
        long millis = (System.nanoTime() - startedAt) / 1_000_000L;
        messages.send(sender.bukkit(), Keys.RELOADED, Text.placeholder("ms", String.valueOf(millis)));
    }

    @FromConfig(value = "version", fallbackName = "version", description = "Read the version this server runs")
    @Permission(Permissions.ADMIN_VERSION)
    public void version(Sender sender) {
        messages.send(sender.bukkit(), Keys.VERSION, Text.placeholder("version", version));
    }

    @FromConfig(
            value = "doctor",
            fallbackName = "doctor",
            description = "Say how this plugin is, in one line per thing that can be wrong")
    @Permission(Permissions.ADMIN_DOCTOR)
    public void doctor(Sender sender) {
        messages.send(sender.bukkit(), Keys.DOCTOR_HEADER);
        scheduler.async(() -> say(sender, HealthReport.run(health.get())));
    }

    @FromConfig(
            value = "lang-set-player",
            fallbackName = "lang set-player",
            description = "Set the language another player reads")
    @Permission(Permissions.ADMIN_LANGUAGE)
    public void setLanguageOf(
            Sender sender,
            @Arg("player") @SuggestUsing(PlayerNames.KEY) String name,
            @Arg("language") @SuggestUsing(LanguageSuggestions.KEY) String language) {
        anotherPlayer.set(sender.bukkit(), name, language);
    }

    @FromConfig(
            value = "lang-reset-player",
            fallbackName = "lang reset-player",
            description = "Clear the language another player chose")
    @Permission(Permissions.ADMIN_LANGUAGE)
    public void resetLanguageOf(Sender sender, @Arg("player") @SuggestUsing(PlayerNames.KEY) String name) {
        anotherPlayer.reset(sender.bukkit(), name);
    }

    private void say(Sender sender, HealthReport report) {
        for (HealthReport.Entry entry : report.entries()) {
            messages.send(
                    sender.bukkit(),
                    switch (entry.result().status()) {
                        case OK -> Keys.DOCTOR_OK;
                        case WARN -> Keys.DOCTOR_WARN;
                        case FAIL -> Keys.DOCTOR_FAIL;
                    },
                    Text.placeholder("check", entry.name()),
                    Text.placeholder("said", entry.result().message()));
        }
        messages.send(sender.bukkit(), report.hasFailure() ? Keys.DOCTOR_UNWELL : Keys.DOCTOR_WELL);
    }
}
