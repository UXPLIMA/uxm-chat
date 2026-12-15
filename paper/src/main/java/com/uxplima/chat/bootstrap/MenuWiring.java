package com.uxplima.chat.bootstrap;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.uxplima.chat.adapter.inbound.gui.Windows;
import com.uxplima.uxmlib.bedrock.BedrockDetector;
import com.uxplima.uxmlib.bedrock.BedrockScreen;
import com.uxplima.uxmlib.common.Log;
import com.uxplima.uxmlib.gui.CatalogueWords;
import com.uxplima.uxmlib.gui.anvil.AnvilInput;
import com.uxplima.uxmlib.gui.input.TextInputInstaller;
import com.uxplima.uxmlib.gui.style.MenuSoundsFile;
import com.uxplima.uxmlib.menu.MenuBasics;
import com.uxplima.uxmlib.menu.Menus;
import com.uxplima.uxmlib.menu.binding.MenuBindings;
import com.uxplima.uxmlib.menu.binding.MenuPlaceholders;
import com.uxplima.uxmlib.menu.property.CatalogTextPrompt;
import com.uxplima.uxmlib.menu.providers.IconProviders;
import com.uxplima.uxmlib.menu.render.EditorRenderer;
import com.uxplima.uxmlib.menu.render.ItemRenderer;
import com.uxplima.uxmlib.menu.render.MenuRenderer;
import com.uxplima.uxmlib.menu.runtime.MenuListener;

final class MenuWiring {

    record Window(String id, int rows) {}

    private final Core core;
    private final MenuBindings bindings = new MenuBindings();
    private final Menus engine;
    private final Windows windows;
    private final CatalogueWords words;
    private final CatalogTextPrompt prompt;
    private final MenuListener clicks;
    private final AnvilInput anvil;
    private final Runnable uninstallInput;
    private final List<Window> files = new ArrayList<>();

    MenuWiring(Core core) {
        this.core = Objects.requireNonNull(core, "core");
        var plugin = core.plugin();
        var scheduler = core.scheduler();
        this.words = new CatalogueWords(core.messages(), core.styler());
        MenuRenderer renderer = new MenuRenderer(
                new ItemRenderer(words, () -> core.styler().theme(), bindings.placeholders(), IconProviders.defaults()),
                bindings.conditions());
        BedrockDetector bedrock = BedrockDetector.forServer(plugin.getServer());
        this.engine = Menus.builder(renderer, scheduler, bindings.lists())
                .editorRenderer(new EditorRenderer(words, () -> core.styler().theme()))
                .openRegistries(bindings.actions(), bindings.conditions())
                .bedrock(bedrock, BedrockScreen.forServer(plugin.getServer()))
                .build();
        MenuBasics.register(bindings, engine);
        MenuPlaceholders.registerPaging(bindings.placeholders());
        MenuSoundsFile sounds = MenuSoundsFile.read(core.folder().resolve("config.conf"), "menu.sounds");
        core.settings().afterReload(sounds::reload);
        this.clicks = MenuListener.builder(renderer, bindings.actions(), bindings.conditions(), scheduler, plugin)
                .feedback(sounds)
                .build();
        clicks.install();
        Log log = Log.of(plugin.getLogger());
        this.windows = new Windows(engine, core.messages(), core.folder(), log);
        this.anvil = new AnvilInput(plugin);
        anvil.install();
        TextInputInstaller.Installed input = TextInputInstaller.install(
                plugin,
                core.folder(),
                anvil,
                words,
                scheduler,
                log,
                bedrock,
                BedrockScreen.forServer(plugin.getServer()));
        this.prompt = input.textInput()::prompt;
        this.uninstallInput = input.uninstall();
        core.settings().afterReload(this::readAll);
    }

    MenuBindings bindings() {
        return bindings;
    }

    Menus engine() {
        return engine;
    }

    Windows windows() {
        return windows;
    }

    CatalogueWords words() {
        return words;
    }

    CatalogTextPrompt prompt() {
        return prompt;
    }

    void file(String id, int rows) {
        files.add(new Window(id, rows));
    }

    void readAll() {
        for (Window window : files) {
            windows.read(window.id(), window.rows());
        }
        for (String unanswered : bindings.validate(windows.specs())) {
            core.logger().warn("A window file names '{}', and nothing answers it.", unanswered);
        }
    }

    void close() {
        clicks.uninstall();
        uninstallInput.run();
        anvil.uninstall();
    }
}
