package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl;

import com.badbones69.crazycrates.paper.CrazyCrates;
import com.badbones69.crazycrates.paper.api.objects.gacha.DatabaseManager;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopManager;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.*;
import com.badbones69.crazycrates.paper.api.objects.gacha.util.RunnableException;
import org.bukkit.entity.Player;

import java.awt.image.BufferedImage;
import java.util.HashMap;

public abstract class BaseMenu implements MCGUIContent {
    private static final CanvasSettings CANVAS_SETTINGS = new CanvasSettings(1024, 640, true, 0);
    protected static final CrazyCrates plugin = CrazyCrates.getPlugin();
    protected static final DatabaseManager databaseManager = plugin.getCrateManager().getDatabaseManager();
    protected static final ShopManager shopManager = databaseManager.getShopManager();

    @Override
    public final CanvasSettings canvasSettings() {
        return CANVAS_SETTINGS;
    }

    protected final void addImage(MapMenu menu, String name, int x, int y) {
        BufferedImage image = MenuUtils.loadImage(name);
        if (image != null) menu.addImage(name, image, x, y);
    }

    protected final void addScaledImage(MapMenu menu, String name, int x, int y) {
        BufferedImage image = MenuUtils.loadImage(name);
        if (image != null) menu.addImage(name, MenuUtils.scaleBy2(image), x, y);
    }

    protected final void addScaledImageBy(MapMenu menu, String name, int x, int y, int scale) {
        BufferedImage image = MenuUtils.loadImage(name);
        if (image != null) menu.addImage(name, MenuUtils.scaleBy(image, scale), x, y);
    }

    protected final void openMenu(ButtonClick b, MenuType type) {
        b.close();
        Player player = b.player();
        MenuUtils.OPEN_MENUS.computeIfAbsent(player.getUniqueId(), _ -> new HashMap<>()).computeIfAbsent(type, a -> new MapMenu(a.getMenu())).open(player);
    }

    protected static void runAsync(RunnableException runnable) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                runnable.run();
            } catch (Exception e) {
                plugin.getLogger().severe("An error occurred while running an async task: " + e);
                e.printStackTrace();
            }
        });
    }
}
