package com.celestial.autototem;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

public final class Hud {
    public static int width(Config config) {
        return config.compactHud ? 62 : 150;
    }

    public static int height(Config config) {
        return config.compactHud ? 16 : 58;
    }

    private Hud() {
    }

    public static int x(Config config, int screenWidth) {
        return (int) Math.round(config.hudX * Math.max(0, screenWidth - width(config)));
    }

    public static int y(Config config, int screenHeight) {
        return (int) Math.round(config.hudY * Math.max(0, screenHeight - height(config)));
    }

    public static void draw(DrawContext context, int x, int y) {
        Config config = CelestialAutoTotem.config();
        TotemController controller = CelestialAutoTotem.controller();
        TextRenderer text = MinecraftClient.getInstance().textRenderer;

        context.fill(x, y, x + width(config), y + height(config), 0xB0101418);
        context.fill(x, y, x + 2, y + height(config), Theme.ACCENT);
        if (config.compactHud) {
            int color = config.enabled ? Theme.ACCENT : Theme.MUTED;
            context.drawText(text, "Tótems: " + controller.totemCount(), x + 7, y + 4, color, true);
            return;
        }
        String delay = config.cooldown ? config.delayMs + " ms" : "sin retraso";
        context.drawText(text, "AutoTotem: " + (config.enabled ? "ON" : "OFF"), x + 7, y + 5, Theme.ACCENT, true);
        context.drawText(text, "Tótems: " + controller.totemCount(), x + 7, y + 18, Theme.TEXT, true);
        context.drawText(text, "Retraso: " + delay, x + 7, y + 31, Theme.TEXT, true);
        context.drawText(text, controller.state().label, x + 7, y + 44, Theme.MUTED, true);
    }
}
