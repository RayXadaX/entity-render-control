package dev.entityrendercontrol;

import static dev.entityrendercontrol.RenderControl.preferences;
import static dev.entityrendercontrol.RenderControl.tr;

import java.text.Collator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.world.entity.EntityType;
import java.util.Locale;
import java.util.TreeSet;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.MobCategory;
import com.mojang.blaze3d.platform.InputConstants;

final class ControlScreen extends Screen {
    private final Screen parent;
    private List<EntityOption> options;
    private EntityList list;
    private Button global;
    private String query = "";
    private String namespace = "";
    private String category = "";
    private static final List<Integer> RANGES = List.of(0, 8, 16, 24, 32, 48, 64, 96, 128, 192, 256, 512);
    private String state = "all";
    private final Map<EntityType<?>, Counts> counts = new IdentityHashMap<>();
    private int ticks;
    private static final class Counts {
        int loaded;
        int blocked;
    }
    private Component counter;
    private boolean saved = true;
    private int left;
    private int panelWidth;

    ControlScreen(Screen parent) {
        super(tr("title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(620, width - 16);
        left = (width - panelWidth) / 2;
        Collator order = Collator.getInstance(Locale.forLanguageTag(minecraft.options.languageCode.replace('_', '-')));
        options = new ArrayList<>();
        var namespaces = new TreeSet<String>();
        BuiltInRegistries.ENTITY_TYPE.forEach(type -> {
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            String name = type.getDescription().getString();
            if (name.equals(type.getDescriptionId())) {
                name = id.getPath().replace('_', ' ');
            }
            options.add(new EntityOption(type, id.toString(), name, id.getNamespace(), type.getCategory().getSerializedName(),
                    normalize(name + " " + id)));
            namespaces.add(id.getNamespace());
        });
        options.sort(Comparator.comparing(EntityOption::name, order).thenComparing(EntityOption::id));

        int half = (panelWidth - 4) / 2;
        int third = (panelWidth - 8) / 3;
        global = button(RenderControl.status(), left, 25, half, () -> {
            saved = RenderControl.toggle(minecraft);
            refreshStatus();
        });
        button(tr("profiles"), left + half + 4, 25, panelWidth - half - 4,
                () -> minecraft.gui.setScreen(new ProfileScreen(this)));
        var search = new EditBox(font, left, 49, panelWidth - 104, 20, tr("search"));
        search.setHint(tr("search"));
        search.setValue(query);
        addRenderableWidget(search);
        addRenderableWidget(CycleButton.<String>builder(RenderControl::tr, state)
                .withValues(List.of("all", "visible", "hidden")).displayOnlyValue()
                .create(left + panelWidth - 100, 49, 100, 20, tr("state"), (button, value) -> {
                    state = value;
                    filter();
                }));

        var categories = new ArrayList<>(List.of(""));
        Arrays.stream(MobCategory.values()).map(MobCategory::getSerializedName).forEach(categories::add);
        addRenderableWidget(CycleButton.<String>builder(
                value -> value.isEmpty() ? tr("all") : tr("category." + value), category)
                .withValues(categories).create(left, 73, half, 20, tr("category"), (button, value) -> {
                    category = value;
                    filter();
                }));

        var mods = new ArrayList<>(List.of(""));
        mods.addAll(namespaces);
        addRenderableWidget(CycleButton.<String>builder(
                value -> value.isEmpty() ? tr("all") : Component.literal(value), namespace)
                .withValues(mods).create(left + half + 4, 73, panelWidth - half - 4, 20,
                        tr("namespace"), (button, value) -> {
                            namespace = value;
                            filter();
                        }));

        list = addRenderableWidget(new EntityList(panelWidth, Math.max(1, height - 164)));
        list.setX(left);
        search.setResponder(value -> {
            query = value;
            filter();
        });
        button(tr("show_all"), left, height - 48, third, () -> updateAll(false, false));
        button(tr("hide_all"), left + third + 4, height - 48, third, () -> updateAll(true, false));
        button(tr("reset"), left + 2 * (third + 4), height - 48, panelWidth - 2 * (third + 4),
                () -> updateAll(false, true));
        button(CommonComponents.GUI_DONE, left, height - 24, panelWidth, this::onClose);
        filter();
        refreshStatus();
    }

    private Button button(Component label, int x, int y, int w, Runnable action) {
        return addRenderableWidget(Button.builder(label, button -> action.run()).bounds(x, y, w, 20).build());
    }

    private void filter() {
        String needle = normalize(query.strip());
        list.replaceEntries(options.stream()
                .filter(option -> category.isEmpty() || category.equals(option.category()))
                .filter(option -> namespace.isEmpty() || namespace.equals(option.namespace()))
                .filter(option -> option.searchText().contains(needle))
                .filter(option -> state.equals("all") || preferences.hidden().contains(option.id()) == state.equals("hidden"))
                .map(Row::new).toList());
        list.setScrollAmount(0);
    }

    private void updateAll(boolean hide, boolean reset) {
        if (reset) {
            preferences.hidden().clear();
            preferences.limits().clear();
        } else {
            preferences.setHidden(list.children().stream().map(row -> row.option.id()).toList(), hide);
        }
        changed();
    }

    private void changed() {
        saved = RenderControl.commit();
        if (!state.equals("all")) filter();
        refreshStatus();
    }

    @Override
    public void tick() {
        super.tick();
        if (++ticks % 10 == 0) refreshStatus();
    }

    private void refreshStatus() {
        counts.clear();
        int loaded = 0;
        int blocked = 0;
        if (minecraft.level != null) {
            var camera = minecraft.gameRenderer.mainCamera().position();
            for (var entity : minecraft.level.entitiesForRendering()) {
                var count = counts.computeIfAbsent(entity.getType(), key -> new Counts());
                count.loaded++;
                loaded++;
                if (RenderControl.hidden(entity, camera.x, camera.y, camera.z)) {
                    count.blocked++;
                    blocked++;
                }
            }
        }
        counter = saved ? tr("counts", loaded, blocked, ProfileScreen.label(preferences.active))
                : tr("save_error");
        global.setMessage(RenderControl.status());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        graphics.fill(0, 0, width, height, 0xee101319);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        graphics.text(font, title, left, 10, 0xfff4f7fb);
        graphics.fill(left, 21, left + panelWidth, 22, 0xff4b9e92);
        graphics.text(font, fit(counter.getString(), panelWidth), left, height - 61,
                saved ? 0xffacbecb : 0xffff9292);
        if (list.children().isEmpty()) {
            graphics.centeredText(font, tr("empty"), width / 2, 109, 0xffacbecb);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if ((!(getFocused() instanceof EditBox) || event.key() >= InputConstants.KEY_F1)
                && RenderControl.toggleKey.matches(event)) {
            saved = RenderControl.toggle(minecraft);
            refreshStatus();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private String fit(String value, int space) {
        if (font.width(value) <= space) {
            return value;
        }
        return font.plainSubstrByWidth(value, Math.max(0, space - font.width("…"))) + "…";
    }

    private record EntityOption(EntityType<?> type, String id, String name, String namespace, String category, String searchText) {}

    private final class EntityList extends ObjectSelectionList<Row> {
        EntityList(int w, int h) {
            super(ControlScreen.this.minecraft, w, h, 97, 29);
            centerListVertically = false;
        }

        @Override
        public int getRowWidth() {
            return width - 16;
        }

        @Override
        public int scrollBarX() {
            return getX() + width - 6;
        }
    }

    private final class Row extends ObjectSelectionList.Entry<Row> {
        private final EntityOption option;
        private final String name;
        private final String id;
        private final Component visible = tr("visible");
        private final Component hidden = tr("hidden");

        Row(EntityOption option) {
            this.option = option;
            name = fit(option.name(), list.getRowWidth() - 188);
            id = fit(option.id(), list.getRowWidth() - 188);
        }

        private boolean isHidden() {
            return preferences.hidden().contains(option.id());
        }

        private boolean toggle() {
            if (!preferences.hidden().remove(option.id())) {
                preferences.hidden().add(option.id());
            }
            changed();
            return true;
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (event.x() >= getContentRight() - 119 && event.x() < getContentRight() - 64) {
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) return cycleRange(1);
                if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) return cycleRange(-1);
            }
            return event.button() == InputConstants.MOUSE_BUTTON_LEFT && toggle();
        }

        private boolean cycleRange(int step) {
            int index = RANGES.indexOf(preferences.limits().getOrDefault(option.id(), 0));
            int next = RANGES.get(Math.floorMod(index + step, RANGES.size()));
            if (next == 0) preferences.limits().remove(option.id());
            else preferences.limits().put(option.id(), next);
            saved = RenderControl.commit();
            refreshStatus();
            return true;
        }

        @Override
        public boolean keyPressed(KeyEvent event) {
            if (event.key() == InputConstants.KEY_RIGHT) return cycleRange(1);
            if (event.key() == InputConstants.KEY_LEFT) return cycleRange(-1);
            return (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_SPACE
                    || event.key() == InputConstants.KEY_NUMPADENTER) && toggle();
        }

        @Override
        public Component getNarration() {
            return tr("row", option.name(), option.id(), isHidden() ? hidden : visible);
        }

        @Override
        public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
            int x = getContentX();
            int y = getContentY();
            int end = getContentRight();
            boolean off = isHidden();
            graphics.fill(x, y, end, getContentBottom(), hovered || isFocused() ? 0xff303c49 : 0xff202833);
            graphics.text(font, name, x + 5, y + 3, 0xfff4f7fb);
            graphics.text(font, id, x + 5, y + 13, 0xffacbecb);
            var count = counts.get(option.type());
            String totals = count == null ? "0/0" : count.loaded + "/" + count.blocked;
            graphics.centeredText(font, fit(totals, 52), end - 146, getContentYMiddle() - 4, 0xffacbecb);
            var limit = preferences.limits().get(option.id());
            graphics.fill(end - 119, y + 4, end - 65, getContentBottom() - 4, 0xff273951);
            graphics.centeredText(font, limit == null ? tr("range") : tr("blocks", limit),
                    end - 92, getContentYMiddle() - 4, 0xffb7daff);
            graphics.fill(end - 63, y + 4, end - 4, getContentBottom() - 4, off ? 0xff4e3440 : 0xff224941);
            graphics.centeredText(font, off ? hidden : visible, end - 33, getContentYMiddle() - 4,
                    off ? 0xffffb4c8 : 0xffa3f4dd);
        }
    }
}
