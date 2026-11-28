package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.shop;

import com.badbones69.crazycrates.paper.CrazyCrates;
import com.badbones69.crazycrates.paper.api.objects.gacha.data.PlayerBaseProfile;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.ShopID;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.LimitManager;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopData;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopItem;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopManager;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.ItemRepo;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MapMenu;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuType;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuUtils;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.atlas.AtlasParser;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.BaseMenu;
import cz.dan.renderWrapper.RenderWrapper;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public abstract class ShopBase extends BaseMenu {
    protected static final int[][][] positions = new int[2][9][2];
    private static final BufferedImage blank = MenuUtils.loadImage("shop/blank");
    public static final AtlasParser INSTANCE;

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
        Path path = CrazyCrates.getPlugin().getDataFolder().toPath();
        INSTANCE = AtlasParser.load(path.resolve("mcgui/atlas/atlas.json"), path.resolve("mcgui/atlas/atlas.png"));
    }

    private void generateHovers() {
        ShopManager shopManager = databaseManager.getShopManager();
        LimitManager limitManager = shopManager.getLimitManager();
        for (ShopData shop : shopManager.getShops()) {
            for (ShopItem item : shop.sorted().toList()) {
                if (!item.isUnlimited()) {
                    int limit = item.limit();
                }




//                ItemMeta itemMeta = stack.getItemMeta();
//                List<Component> lore = itemMeta.lore();
//
//                System.out.println("Processing item: " + itemMeta.displayName() + " with hashcode: " + item.hashCode());
//
//                if (lore != null) {
//                    System.out.println("Rendering lore for item: " + itemMeta.displayName() + " with hashcode: " + item.hashCode());
//                    BufferedImage image = RenderWrapper.renderTooltip(lore);
//                    try {
//                        File dataFolder = CrazyCrates.getPlugin().getDataFolder();
//                        ImageIO.write(image, "png", new File(dataFolder, "mcgui/textures/shop/lore/" + lore.hashCode() + ".png"));
//                    } catch (IOException e) {
//                        throw new RuntimeException(e);
//                    }
//                }
            }
        }
    }

    public abstract ShopID shopID();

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
        ShopData data = null;
        ShopManager shopManager = databaseManager.getShopManager();
        for (ShopData shop : shopManager.getShops()) {
            if (shop.shopID() == shopID()) {
                data = shop;
                break;
            }
        }
        if (data == null) return;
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
                    menu.addImage("item" + index, name, x, y);
                    menu.addButton(x, y, 36, 36);
                } else {
                    menu.addImage("blank", blank, x, y);
                }
                index++;
            }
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
