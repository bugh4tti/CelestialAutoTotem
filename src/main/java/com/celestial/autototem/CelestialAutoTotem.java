package com.celestial.autototem;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class CelestialAutoTotem implements ClientModInitializer {
    public static final String MOD_ID = "celestialautototem";
    public static final Logger LOGGER = LoggerFactory.getLogger("CelestialAutoTotem");

    private static Config config;
    private static TotemController controller;

    public static Config config() {
        return config;
    }

    public static TotemController controller() {
        return controller;
    }

    @Override
    public void onInitializeClient() {
        config = Config.load();
        controller = new TotemController(config);

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));
        KeyBinding openMenu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.celestialautototem.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, category));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenu.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ConfigScreen(null));
                }
            }
            controller.tick(client);
        });

        HudElementRegistry.addLast(Identifier.of(MOD_ID, "hud"), (context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (config.hud && client.player != null && !client.options.hudHidden && !(client.currentScreen instanceof HudPositionScreen)) {
                Hud.draw(context, Hud.x(config, context.getScaledWindowWidth()), Hud.y(config, context.getScaledWindowHeight()));
            }
        });

        LOGGER.info("CelestialAutoTotem cargado");
    }
}
