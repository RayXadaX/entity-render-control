package dev.entityrendercontrol;

import static dev.entityrendercontrol.RenderControl.preferences;
import static dev.entityrendercontrol.RenderControl.tr;

import java.util.ArrayList;
import java.util.TreeSet;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

final class ProfileScreen extends Screen {
    private final Screen parent;
    private EditBox name;
    private Component message = Component.empty();

    ProfileScreen(Screen parent) {
        super(tr("profiles"));
        this.parent = parent;
    }

    static Component label(String value) {
        return value.equals(Preferences.DEFAULT) ? tr("default_profile") : Component.literal(value);
    }

    @Override
    protected void init() {
        int w = Math.min(width - 16, 360);
        int x = (width - w) / 2;
        int y = height / 2 - 51;
        int third = (w - 8) / 3;
        var names = new ArrayList<>(preferences.profiles.keySet());
        names.sort(String.CASE_INSENSITIVE_ORDER);
        addRenderableWidget(CycleButton.<String>builder(this::shortLabel, preferences.active)
                .withValues(names).create(x, y, w, 20, tr("profile"),
                        (button, value) -> {
                            preferences.active = value;
                            finish();
                        }));
        name = addRenderableWidget(new EditBox(font, x, y + 26, w, 20, tr("profile_name")));
        name.setHint(tr("profile_name"));
        name.setMaxLength(28);
        button(tr("copy_profile"), x, y + 52, third, () -> store(false));
        button(tr("rename"), x + third + 4, y + 52, third, () -> store(true)).active = canDelete();
        button(tr("delete"), x + 2 * (third + 4), y + 52, w - 2 * (third + 4),
                () -> minecraft.gui.setScreen(new net.minecraft.client.gui.screens.ConfirmScreen(confirmed -> {
                    if (confirmed) {
                        preferences.profiles.remove(preferences.active);
                        preferences.active = Preferences.DEFAULT;
                        message = savedMessage();
                    }
                    minecraft.gui.setScreen(this);
                }, tr("delete_title"), tr("delete_detail", label(preferences.active))))).active = canDelete();
        button(CommonComponents.GUI_DONE, x, y + 92, w, this::onClose);
    }

    private Component shortLabel(String value) {
        String text = label(value).getString();
        int max = Math.min(width - 16, 360) - font.width(tr("profile")) - 25;
        return font.width(text) <= max ? label(value)
                : Component.literal(font.plainSubstrByWidth(text, Math.max(0, max - font.width("…"))) + "…");
    }

    private Button button(Component label, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(label, button -> action.run()).bounds(x, y, w, 20).build());
    }

    private boolean canDelete() {
        return !Preferences.DEFAULT.equals(preferences.active);
    }

    private void store(boolean rename) {
        String value = name.getValue().strip();
        if (value.isEmpty() || preferences.profiles.keySet().stream().anyMatch(value::equalsIgnoreCase)) {
            message = tr("invalid_profile");
            return;
        }
        var contents = new TreeSet<>(preferences.hidden());
        if (rename) {
            preferences.profiles.remove(preferences.active);
        }
        preferences.profiles.put(value, contents);
        preferences.active = value;
        finish();
    }

    private Component savedMessage() {
        return RenderControl.commit() ? Component.empty() : tr("save_error");
    }

    private void finish() {
        message = savedMessage();
        rebuildWidgets();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float delta) {
        graphics.fill(0, 0, width, height, 0xee101319);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int x, int y, float delta) {
        super.extractRenderState(graphics, x, y, delta);
        graphics.centeredText(font, title, width / 2, height / 2 - 70, 0xfff4f7fb);
        graphics.centeredText(font, message, width / 2, height / 2 + 27, 0xffffb4c8);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
