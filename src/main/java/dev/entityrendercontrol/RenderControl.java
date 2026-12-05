package dev.entityrendercontrol;

import java.nio.file.Path;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import com.mojang.blaze3d.platform.InputConstants;

public final class RenderControl implements ClientModInitializer {
    static final String ID = "entity_render_control";
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("entity-render-control.json");
    private static volatile Set<EntityType<?>> hiddenTypes = Set.of();
    private static final SystemToast.SystemToastId TOAST = new SystemToast.SystemToastId(1800);
    static Preferences preferences;
    static KeyMapping toggleKey;

    @Override
    public void onInitializeClient() {
        preferences = Preferences.load(PATH);
        refreshVisibility();

        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "controls"));
        var panelKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.entity_render_control.panel", InputConstants.KEY_F7, category));
        toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.entity_render_control.toggle", InputConstants.KEY_F8, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.consumeClick()) {
                toggle(client);
            }
            while (panelKey.consumeClick()) {
                if (client.gui.screen() == null) {
                    client.gui.setScreen(new ControlScreen(null));
                }
            }
        });
    }

    public static boolean hidden(EntityType<?> type) {
        return hiddenTypes.contains(type);
    }

    static void refreshVisibility() {
        if (!preferences.enabled || preferences.hidden().isEmpty()) {
            hiddenTypes = Set.of();
            return;
        }
        Set<EntityType<?>> resolved = Collections.newSetFromMap(new IdentityHashMap<>());
        for (String value : preferences.hidden()) {
            Identifier id = Identifier.tryParse(value);
            if (id != null) {
                BuiltInRegistries.ENTITY_TYPE.getOptional(id).ifPresent(resolved::add);
            }
        }
        hiddenTypes = resolved;
    }

    static boolean commit() {
        refreshVisibility();
        return preferences.save(PATH);
    }

    static boolean toggle(Minecraft client) {
        preferences.enabled = !preferences.enabled;
        boolean saved = commit();
        SystemToast.addOrUpdate(client.gui.toastManager(), TOAST, tr("title"),
                saved ? status() : tr("save_error"));
        return saved;
    }

    static Component status() {
        return tr(preferences.enabled ? "enabled" : "disabled");
    }

    static Component tr(String key, Object... arguments) {
        return Component.translatable(ID + "." + key, arguments);
    }
}
