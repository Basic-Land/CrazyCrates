package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui;

import com.badbones69.crazycrates.paper.CrazyCrates;
import com.badbones69.crazycrates.paper.api.objects.gacha.util.TickedCache;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MenuUtils {
    public static final TickedCache<UUID, Map<MenuType, MapMenu>> OPEN_MENUS = new TickedCache<>(6000);
    private static final Map<String, BufferedImage> IMAGE_CACHE = new HashMap<>();

    private static BufferedImage scaleBy(BufferedImage source, int scale) {
        if (source == null) return null;
        BufferedImage scaled = new BufferedImage(source.getWidth() * scale, source.getHeight() * scale, source.getType());
        Graphics2D g = scaled.createGraphics();
        g.drawImage(source, 0, 0, scaled.getWidth(), scaled.getHeight(), null);
        g.dispose();
        return scaled;
    }

    public static String stripPng(String name) {
        return name.toLowerCase().endsWith(".png") ? name.substring(0, name.length() - 4) : name;
    }

    /**
     * Loads mcgui/textures/<n>.png (name may be given with or without .png). Returns null on failure.
     */
    public static BufferedImage loadImage(String name) {
        return loadImage(name, 1);
    }

    public static BufferedImage loadImage(String name, int scaleBy) {
        if (name == null || name.isEmpty()) return null;
        String stripped = stripPng(name);
        return IMAGE_CACHE.computeIfAbsent(stripped + "_" + scaleBy, n -> {
            File file = CrazyCrates.getPlugin().getDataFolder().toPath().resolve("mcgui/textures/" + stripped + ".png").toFile();
            try {
                BufferedImage img = ImageIO.read(file);
                if (img == null) log("Not a readable image: " + file);
                if (scaleBy > 1) img = scaleBy(img, scaleBy);
                return img;
            } catch (Exception e) {
                log("Could not load image '" + n + "': " + e);
                return null;
            }
        });
    }

    public static void log(String message) {
        CrazyCrates.getPlugin().getLogger().info("[MapMenu] " + message);
    }
}
