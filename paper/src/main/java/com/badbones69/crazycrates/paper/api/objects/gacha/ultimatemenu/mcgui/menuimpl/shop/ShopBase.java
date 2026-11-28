package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.shop;

import com.badbones69.crazycrates.paper.CrazyCrates;
import com.badbones69.crazycrates.paper.api.builders.LegacyItemBuilder;
import com.badbones69.crazycrates.paper.api.objects.gacha.data.PlayerBaseProfile;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.CurrencyType;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.ShopID;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopData;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopItem;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.ItemRepo;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.Element;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MapMenu;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuType;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuUtils;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.atlas.AtlasParser;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.BaseMenu;
import cz.dan.renderWrapper.RenderWrapper;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public abstract class ShopBase extends BaseMenu {
    protected static final int[][][] positions = new int[2][9][2];
    private static final BufferedImage blank = MenuUtils.loadImage("shop/blank");
    public static AtlasParser INSTANCE;
    private static final File loreDirectory = new File(CrazyCrates.getPlugin().getDataFolder(), "mcgui/textures/shop/lore");
    private static final PlainTextComponentSerializer plainTextSerializer = PlainTextComponentSerializer.plainText();
    private static final Int2ObjectOpenHashMap<List<BufferedImage>> textureCache = new Int2ObjectOpenHashMap<>();
    protected ShopData data = null;
    private final List<ShopItem> sortedData;

    public ShopBase() {
        for (ShopData data : shopManager.getShops()) {;
            if (data.shopID() == shopID()) {
                this.data = data;
                break;
            }
        }
        sortedData = data.sorted().toList();
    }

    static {
        int x = 345, y = 342;
        for (int row = 0; row < positions.length; row++) {
            for (int column = 0; column < positions[row].length; column++) {
                positions[row][column][0] = x;
                positions[row][column][1] = y;
                x += 36;
            }
            x = 345;
            y += 36;
        }
        runAsync(() -> {
            Path path = CrazyCrates.getPlugin().getDataFolder().toPath();
            INSTANCE = AtlasParser.load(path.resolve("mcgui/atlas/atlas.json"), path.resolve("mcgui/atlas/atlas.png"));
            cache();
        });
    }

    protected abstract ShopID shopID();

    private static void cache() {
        for (ShopData shop : shopManager.getShops()) {
            for (ShopItem item : shop.sorted().toList()) {
                ItemStack stack = item.stack().clone();
                LegacyItemBuilder itemBuilder = new LegacyItemBuilder(plugin, stack);

                CurrencyType type = item.currencyType();
                if (type == null) {
                    type = shop.currencyType();
                }

                itemBuilder.addDisplayLore("<green><b>Cena:</b> <white>" + item.price() + type.translateMM());

                List<BufferedImage> images = new ArrayList<>(item.limit() == -1 ? 1 : item.limit());

                if (!item.isUnlimited()) {
                    for (int i = 0; i < item.limit(); i++) {
                        itemBuilder.addDisplayLore("<green><b>Limit:</b> <white>" + i + "/" + item.limit());
                        images.add(cache(itemBuilder));
                    }
                    itemBuilder.addDisplayLore("<red><b>Vykoupil jsi limit!");
                    images.add(cache(itemBuilder));
                } else {
                    itemBuilder.addDisplayLore("<green><b>Limit:</b> <white>neomezeno");
                    images.add(cache(itemBuilder));
                }
                textureCache.put(shop.shopID().name().hashCode() ^ item.id(), images);
            }
        }
    }

    private static BufferedImage cache(LegacyItemBuilder itemBuilder) {
        ItemStack itemStack = itemBuilder.asItemStack();
        itemBuilder.getDisplayLore().removeLast();

        ItemMeta itemMeta = itemStack.getItemMeta();
        List<Component> lore = itemMeta.lore();
        lore.addFirst(itemMeta.customName());

        StringBuilder sb = new StringBuilder();
        for (Component component : lore) {
            sb.append(plainTextSerializer.serialize(component)).append("\n");
        }

        int hash = sb.toString().hashCode();

        File file = new File(loreDirectory, hash + ".png");
        BufferedImage bufferedImage;

        try {
            if (file.exists()) {
                bufferedImage = ImageIO.read(file);
            } else {
                bufferedImage = RenderWrapper.renderTooltip(lore);
                File output = new File(loreDirectory, hash + ".png");
                ImageIO.write(bufferedImage, "png", output);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to save/load shop hover lore from " + file, e);
        }

        return bufferedImage;
    }

    @Override
    public void build(MapMenu menu) {
        addScaledImage(menu, "shop/store", 149, 168);
        addScaledImage(menu, "shop/vote2", 343, 231);
        addScaledImage(menu, "shop/mystic2", 451, 231);
        addScaledImage(menu, "shop/stellar2", 558, 231);

        menu.addField("icon1", "1", 221, 188, 90, 18);
        menu.addField("icon2", "2", 221, 234, 90, 18);
        menu.addField("icon3", "3", 755, 188, 90, 18);
        menu.addField("icon4", "4", 757, 234, 90, 18);

        menu.addButton("vote", 344, 231, 107, 40, b -> {
            Player player = b.player();
            player.playSound(ItemRepo.CLICK);
            openMenu(b, MenuType.VOTE_SHOP);
        });
        menu.addButton("mystic", 451, 231, 107, 40, b -> {
            Player player = b.player();
            player.playSound(ItemRepo.CLICK);
            openMenu(b, MenuType.MYSTIC_SHOP);
        });
        menu.addButton("stellar", 558, 231, 107, 40, b -> {
            Player player = b.player();
            player.playSound(ItemRepo.CLICK);
            openMenu(b, MenuType.STELLAR_SHOP);
        });


        menu.addButton("menu", 479, 412, 49, 32, b -> {
            Player player = b.player();
            player.playSound(ItemRepo.CLICK);
            openMenu(b, MenuType.GACHA);
        });

        setItems(menu);
    }

    private void setItems(MapMenu menu) {
        List<BufferedImage> list = data.sorted().map(item -> {
            ItemStack stack = item.stack();
            ItemMeta itemMeta = stack.getItemMeta();

            Material type = stack.getType();
            String key = type.getKey().toString();
            if (itemMeta.hasCustomModelDataComponent()) {
                return INSTANCE.getTexture(key, itemMeta.getCustomModelDataComponent().getFloats().getFirst());
            }
            return INSTANCE.getTexture(key);
        }).toList();

        int index = 0;
        for (int[][] position : positions) {
            for (int[] ints : position) {
                int x = ints[0];
                int y = ints[1];

                if (index < list.size()) {
                    BufferedImage name = list.get(index);
                    menu.addImage("item_" + index, name, x, y);
                    int finalIndex = index;
                    menu.addButton("item_" + index, x, y, 32, 32, buttonClick -> {
                        Player player = buttonClick.player();
                        shopManager.getLimitManager().getData(player, data.shopID(), sortedData.get(finalIndex), 1);
                        menu.redraw(player);
                    });
                } else {
                    menu.addImage("blank", blank, x, y);
                }
                index++;
            }
        }
    }

    @Override
    public void redraw(MapMenu menu, Player player) {
        if (player == null || menu.getHovered() == null || !menu.getHovered().name().startsWith("item")) return;
        for (Element element : menu.elements()) {
            if (element.kind() != Element.Kind.BUTTON || !element.name().startsWith("item")) {
                continue;
            }

            int i = Integer.parseInt(element.name().split("_")[1]);
            int id = sortedData.get(i).id();
            List<BufferedImage> image = textureCache.get(data.shopID().name().hashCode() ^ id);
            int bought = plugin.getBaseProfileManager().getPlayerBaseProfile(player.getName()).getShops().get(data.shopID()).getOrDefault(id, 0);
            element.setHoverImage(image.get(bought), 32, -12);
        }
    }

    @Override
    public void populate(MapMenu menu, Player player) {
        PlayerBaseProfile baseProfile = plugin.getBaseProfileManager().getPlayerBaseProfile(player.getName());
        menu.setFieldValue(1, baseProfile.getMysticTokens());
        menu.setFieldValue(2, baseProfile.getStellarShards());
        menu.setFieldValue(3, baseProfile.getVoteTokens());
        menu.setFieldValue(4, baseProfile.getPremiumCurrency());
    }
}
