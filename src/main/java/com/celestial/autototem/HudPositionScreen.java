package com.celestial.autototem;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/** Arrastra el HUD con el dedo o el mouse. */
public final class HudPositionScreen extends Screen {
    private final Screen parent;
    private final Config config = CelestialAutoTotem.config();

    public HudPositionScreen(Screen parent) {
        super(Text.literal("Mover HUD"));
        this.parent = parent;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x80060A10);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        Hud.draw(context, Hud.x(config, width), Hud.y(config, height));
        String help = "Arrastra el HUD";
        context.drawText(textRenderer, help, (width - textRenderer.getWidth(help)) / 2, 10, Theme.TEXT, true);
        int bx = width / 2 - 40;
        context.fill(bx, height - 30, bx + 80, height - 10, Theme.ACCENT);
        context.drawText(textRenderer, "Listo", width / 2 - textRenderer.getWidth("Listo") / 2, height - 24, Theme.PANEL, false);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.x() >= width / 2 - 40 && click.x() < width / 2 + 40 && click.y() >= height - 30 && click.y() < height - 10) {
            close();
        } else {
            move(click);
        }
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        move(click);
        return true;
    }

    private void move(Click click) {
        config.hudX = (click.x() - Hud.width(config) / 2.0) / Math.max(1, width - Hud.width(config));
        config.hudY = (click.y() - Hud.height(config) / 2.0) / Math.max(1, height - Hud.height(config));
        config.sanitize();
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
}
