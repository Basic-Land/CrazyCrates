package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.preview;

import com.badbones69.crazycrates.paper.api.objects.Crate;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.ButtonClick;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MapMenu;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuType;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.DisplaySettings;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import java.util.stream.Stream;

public class PreviewMenuCommon extends ItemDisplay {
    private final Player player;
    private final Crate crate;

    public PreviewMenuCommon(Player player, Crate crate) {
        super();
        this.player = player;
        this.crate = crate;
    }


    @Override
    public DisplaySettings displaySettings() {
        return new DisplaySettings(2, 9, 352, 265, 36, 36);
    }

    @Override
    public String loreDirectoryName() {
        return "preview";
    }

    @Override
    public void cache() {

    }

    @Override
    public Stream<ItemStack> getItems() {
        return crate.getPreviewItems(player, crate.getTier("common")).stream();
    }

    @Override
    public Consumer<ButtonClick> getClickAction(int index) {
        return buttonClick -> {};
    }

    @Override
    public BufferedImage getHoverImage(Player player, int buttonIndex) {
        return null;
    }

    @Override
    public void build(MapMenu menu) {
        addScaledImage(menu, "preview/preview", 336, 193);
        menu.addButton("home preview", 496, 409, 32, 32, b -> {
            openMenu(b, MenuType.PREVIEW, crate);
        });
        setItems(menu);
    }

    @Override
    public void populate(MapMenu menu, Player player) {

    }

    @Override
    public MenuType menuType() {
        return MenuType.PREVIEW_COMMON;
    }
}
