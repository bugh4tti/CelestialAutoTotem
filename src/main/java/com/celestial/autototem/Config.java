package com.celestial.autototem;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Ajustes persistentes en config/celestialautototem.json. */
public final class Config {
    public static final int LIMIT_MS = 2000;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("celestialautototem.json");

    public boolean enabled = true;
    public boolean cooldown = false;
    public int delayMs = 100;
    public int minDelayMs = 0;
    public int maxDelayMs = 500;
    public boolean inventoryDetection = true;
    public boolean notifications = true;
    public boolean hud = true;
    public boolean offhandProtection = true;
    public boolean antiGhost = true;
    public boolean compactHud = false;
    /** Posición del HUD como fracción de la pantalla (0 a 1). */
    public double hudX = 0.01;
    public double hudY = 0.30;

    public static Config load() {
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                Config config = GSON.fromJson(reader, Config.class);
                if (config != null) {
                    config.sanitize();
                    return config;
                }
            } catch (IOException | RuntimeException e) {
                CelestialAutoTotem.LOGGER.warn("Configuración ilegible, se usan los valores por defecto", e);
            }
        }
        return new Config();
    }

    public void sanitize() {
        minDelayMs = clamp(minDelayMs, 0, LIMIT_MS);
        maxDelayMs = clamp(maxDelayMs, minDelayMs, LIMIT_MS);
        delayMs = clamp(delayMs, minDelayMs, maxDelayMs);
        hudX = Double.isFinite(hudX) ? Math.max(0, Math.min(1, hudX)) : 0.01;
        hudY = Double.isFinite(hudY) ? Math.max(0, Math.min(1, hudY)) : 0.30;
    }

    public int effectiveDelayMs() {
        return cooldown ? delayMs : 0;
    }

    public void reset() {
        Config d = new Config();
        enabled = d.enabled;
        cooldown = d.cooldown;
        delayMs = d.delayMs;
        minDelayMs = d.minDelayMs;
        maxDelayMs = d.maxDelayMs;
        inventoryDetection = d.inventoryDetection;
        notifications = d.notifications;
        hud = d.hud;
        offhandProtection = d.offhandProtection;
        antiGhost = d.antiGhost;
        compactHud = d.compactHud;
        hudX = d.hudX;
        hudY = d.hudY;
        save();
    }

    public void save() {
        sanitize();
        try {
            Files.createDirectories(FILE.getParent());
            Path tmp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(this), StandardCharsets.UTF_8);
            Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            CelestialAutoTotem.LOGGER.warn("No se pudo guardar la configuración", e);
        }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
