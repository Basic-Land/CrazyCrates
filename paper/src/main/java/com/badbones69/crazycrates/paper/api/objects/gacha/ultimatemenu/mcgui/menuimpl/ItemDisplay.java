package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl;

import com.badbones69.crazycrates.paper.CrazyCrates;
import com.badbones69.crazycrates.paper.api.objects.Crate;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.ButtonClick;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.Element;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MapMenu;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuUtils;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.atlas.AtlasParser;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

public abstract class ItemDisplay extends BaseMenu {
    public static AtlasParser INSTANCE;
    protected final int[][][] dimensions;
    protected final BufferedImage blank;
    protected final File loreDirectory;
    protected static final PlainTextComponentSerializer plainTextSerializer = PlainTextComponentSerializer.plainText();
    protected final Int2ObjectOpenHashMap<List<BufferedImage>> textureCache = new Int2ObjectOpenHashMap<>();

    public ItemDisplay() {
        File dataFolder = CrazyCrates.getPlugin().getDataFolder();
        runAsync(() -> {
            Path path = dataFolder.toPath();
            INSTANCE = AtlasParser.load(path.resolve("mcgui/atlas/atlas.json"), path.resolve("mcgui/atlas/atlas.png"));
            cache();
        });
        dimensions = displaySettings().build();
        blank = MenuUtils.loadImage(loreDirectoryName() + "/blank");
        loreDirectory = new File(dataFolder, "mcgui/textures/" + loreDirectoryName() + "/lore");
    }

    //init start
    public abstract DisplaySettings displaySettings();

    public abstract String loreDirectoryName();

    public abstract void cache();

    //init end

    //setting items start

    public abstract Stream<ItemStack> getItems();

    public abstract Consumer<ButtonClick> getClickAction(int index);

    //setting items end

    public abstract BufferedImage getHoverImage(Player player, int buttonIndex); // redraw

    public final void setItems(MapMenu menu) {
        List<BufferedImage> list = getItems().map(stack -> {
            ItemMeta itemMeta = stack.getItemMeta();

            Material type = stack.getType();
            String key = type.getKey().toString();
            if (itemMeta.hasCustomModelDataComponent()) {
                return INSTANCE.getTexture(key, itemMeta.getCustomModelDataComponent().getFloats().getFirst());
            }
            return INSTANCE.getTexture(key);
        }).toList();

        int index = 0;
        for (int[][] position : dimensions) {
            for (int[] ints : position) {
                int x = ints[0];
                int y = ints[1];

                if (index < list.size()) {
                    BufferedImage name = list.get(index);
                    menu.addImage("item_" + index, name, x, y);
                    menu.addButton("item_" + index, x, y, 32, 32, getClickAction(index));
                } else {
                    menu.addImage("blank", blank, x, y);
                }
                index++;
            }
        }
    }

    @Override
    public final void redraw(MapMenu menu, Player player) {
        if (player == null || menu.getHovered() == null || !menu.getHovered().name().startsWith("item")) return;
        for (Element element : menu.elements()) {
            if (element.kind() != Element.Kind.BUTTON || !element.name().startsWith("item")) {
                continue;
            }

            int i = Integer.parseInt(element.name().split("_")[1]);
            BufferedImage hoverImage = getHoverImage(player, i);
            element.setHoverImage(hoverImage, 32, -12);
        }
    }
}
