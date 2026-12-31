package com.celestial.autototem;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

/** Menú propio, táctil y con desplazamiento para pantallas pequeñas. */
public final class ConfigScreen extends Screen {
    private static final int ROW_HEIGHT = 24;
    private static final int ROW_STEP = 27;
    private static final int HEADER = 30;

    private final Screen parent;
    private final Config config = CelestialAutoTotem.config();
    private final List<Row> rows = new ArrayList<>();
    private double scroll;
    private Slider dragging;
    private boolean scrolling;

    public ConfigScreen(Screen parent) {
        super(Text.literal("CelestialAutoTotem"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        rows.clear();
        rows.add(new Toggle("AutoTotem", () -> config.enabled, v -> config.enabled = v));
        rows.add(new Toggle("Cooldown (retraso)", () -> config.cooldown, v -> config.cooldown = v));
        rows.add(new Slider("Delay", () -> config.delayMs, v -> config.delayMs = v, () -> config.minDelayMs, () -> config.maxDelayMs));
        rows.add(new Slider("Delay mínimo", () -> config.minDelayMs, v -> {
            config.minDelayMs = v;
            config.maxDelayMs = Math.max(v, config.maxDelayMs);
        }, () -> 0, () -> Config.LIMIT_MS));
        rows.add(new Slider("Delay máximo", () -> config.maxDelayMs, v -> {
            config.maxDelayMs = v;
            config.minDelayMs = Math.min(v, config.minDelayMs);
        }, () -> 0, () -> Config.LIMIT_MS));
        rows.add(new Toggle("Inventory Detection", () -> config.inventoryDetection, v -> config.inventoryDetection = v));
        rows.add(new Toggle("Notifications", () -> config.notifications, v -> config.notifications = v));
        rows.add(new Toggle("HUD", () -> config.hud, v -> config.hud = v));
        rows.add(new Toggle("Offhand Protection", () -> config.offhandProtection, v -> config.offhandProtection = v));
        rows.add(new Toggle("HUD compacto", () -> config.compactHud, v -> config.compactHud = v));
        rows.add(new Toggle("Anti-ghost", () -> config.antiGhost, v -> config.antiGhost = v));
        rows.add(new Button("Mover HUD", () -> client.setScreen(new HudPositionScreen(this))));
        rows.add(new Button("Reset Settings", config::reset));
        rows.add(new Button("Listo", this::close));
    }

    private int panelWidth() {
        return Math.min(300, width - 16);
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int viewTop() {
        return 8 + HEADER;
    }

    private int viewBottom() {
        return height - 8;
    }

    private double maxScroll() {
        return Math.max(0, rows.size() * ROW_STEP - (viewBottom() - viewTop()));
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, Theme.BACKDROP);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        scroll = Math.max(0, Math.min(maxScroll(), scroll));
        int x = left();
        int w = panelWidth();
        context.fill(x, 8, x + w, height - 4, Theme.PANEL);
        context.fill(x, 8, x + w, 10, Theme.ACCENT);
        context.drawText(textRenderer, "CelestialAutoTotem", x + 10, 19, Theme.ACCENT, true);

        context.enableScissor(x, viewTop(), x + w, viewBottom());
        int y = viewTop() - (int) scroll;
        for (Row row : rows) {
            boolean hover = mouseX >= x + 6 && mouseX < x + w - 6 && mouseY >= y && mouseY < y + ROW_HEIGHT;
            context.fill(x + 6, y, x + w - 6, y + ROW_HEIGHT, hover ? Theme.ROW_HOVER : Theme.ROW);
            row.draw(context, x + 6, y, w - 12);
            y += ROW_STEP;
        }
        context.disableScissor();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) {
            return super.mouseClicked(click, doubled);
        }
        int x = left() + 6;
        int w = panelWidth() - 12;
        if (click.x() < x || click.x() >= x + w || click.y() < viewTop() || click.y() >= viewBottom()) {
            return false;
        }
        double offset = click.y() - viewTop() + scroll;
        int index = (int) (offset / ROW_STEP);
        if (index < rows.size() && offset % ROW_STEP < ROW_HEIGHT) {
            Row row = rows.get(index);
            // El deslizador solo responde sobre su barra, así se puede desplazar la lista.
            if (row instanceof Slider slider) {
                if (click.x() >= x + w * 0.45) {
                    dragging = slider;
                    slider.set(click.x(), x, w);
                    return true;
                }
            } else {
                row.click();
                return true;
            }
        }
        scrolling = true;
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging != null) {
            dragging.set(click.x(), left() + 6, panelWidth() - 12);
            return true;
        }
        if (scrolling) {
            scroll -= offsetY;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) {
            dragging = null;
            config.save();
        }
        scrolling = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll -= vertical * ROW_STEP;
        return true;
    }

    @Override
    public void close() {
        config.save();
        client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private abstract class Row {
        final String label;

        Row(String label) {
            this.label = label;
        }

        abstract void draw(DrawContext context, int x, int y, int w);

        void click() {
        }
    }

    private final class Toggle extends Row {
        private final BooleanSupplier getter;
        private final Consumer<Boolean> setter;
        private float animation;
        private long lastFrame = System.nanoTime();

        Toggle(String label, BooleanSupplier getter, Consumer<Boolean> setter) {
            super(label);
            this.getter = getter;
            this.setter = setter;
            this.animation = getter.getAsBoolean() ? 1 : 0;
        }

        @Override
        void draw(DrawContext context, int x, int y, int w) {
            long now = System.nanoTime();
            float step = (now - lastFrame) / 150_000_000f;
            lastFrame = now;
            float target = getter.getAsBoolean() ? 1 : 0;
            animation = target > animation ? Math.min(target, animation + step) : Math.max(target, animation - step);

            context.drawText(textRenderer, label, x + 8, y + 8, Theme.TEXT, false);
            int sx = x + w - 36;
            context.fill(sx, y + 6, sx + 28, y + 18, Theme.mix(Theme.OFF, Theme.ACCENT, animation));
            int knob = sx + 2 + Math.round(16 * animation);
            context.fill(knob, y + 8, knob + 8, y + 16, Theme.TEXT);
        }

        @Override
        void click() {
            setter.accept(!getter.getAsBoolean());
            config.save();
        }
    }

    private final class Slider extends Row {
        private final IntSupplier getter;
        private final Consumer<Integer> setter;
        private final IntSupplier min;
        private final IntSupplier max;

        Slider(String label, IntSupplier getter, Consumer<Integer> setter, IntSupplier min, IntSupplier max) {
            super(label);
            this.getter = getter;
            this.setter = setter;
            this.min = min;
            this.max = max;
        }

        @Override
        void draw(DrawContext context, int x, int y, int w) {
            context.drawText(textRenderer, label, x + 8, y + 3, Theme.TEXT, false);
            context.drawText(textRenderer, getter.getAsInt() + " ms", x + 8, y + 13, Theme.ACCENT, false);
            int start = x + (int) (w * 0.45);
            int end = x + w - 10;
            int range = max.getAsInt() - min.getAsInt();
            float t = range <= 0 ? 0 : (getter.getAsInt() - min.getAsInt()) / (float) range;
            int knob = start + Math.round((end - start) * t);
            context.fill(start, y + 11, end, y + 13, Theme.OFF);
            context.fill(start, y + 11, knob, y + 13, Theme.ACCENT);
            context.fill(knob - 3, y + 6, knob + 3, y + 18, Theme.TEXT);
        }

        void set(double mouseX, int x, int w) {
            double start = x + (int) (w * 0.45);
            double end = x + w - 10;
            double t = Math.max(0, Math.min(1, (mouseX - start) / (end - start)));
            int raw = (int) Math.round(min.getAsInt() + t * (max.getAsInt() - min.getAsInt()));
            int snapped = Math.round(raw / 10f) * 10;
            setter.accept(Math.max(min.getAsInt(), Math.min(max.getAsInt(), snapped)));
            config.sanitize();
        }
    }

    private final class Button extends Row {
        private final Runnable action;

        Button(String label, Runnable action) {
            super(label);
            this.action = action;
        }

        @Override
        void draw(DrawContext context, int x, int y, int w) {
            context.fill(x, y + ROW_HEIGHT - 1, x + w, y + ROW_HEIGHT, Theme.ACCENT);
            context.drawText(textRenderer, label, x + (w - textRenderer.getWidth(label)) / 2, y + 8, Theme.ACCENT, false);
        }

        @Override
        void click() {
            action.run();
        }
    }
}
