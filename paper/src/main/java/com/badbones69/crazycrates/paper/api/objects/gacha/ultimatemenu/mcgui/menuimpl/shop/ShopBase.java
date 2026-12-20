package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.shop;

import com.badbones69.crazycrates.paper.api.objects.Crate;
import com.badbones69.crazycrates.paper.api.objects.gacha.data.PlayerBaseProfile;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.CurrencyType;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.ShopID;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopData;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopItem;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.ItemRepo;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.ButtonClick;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MapMenu;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuType;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.DisplaySettings;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.ItemDisplay;
import com.ryderbelserion.fusion.paper.builders.items.ItemBuilder;
import com.ryderbelserion.fusion.paper.builders.items.types.custom.CustomBuilder;
import cz.dan.renderWrapper.RenderWrapper;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

public abstract class ShopBase extends ItemDisplay {
    private final Crate crate;
    protected ShopData data = null;
    private final List<ShopItem> sortedData;

    public ShopBase(Crate crate) {
        super();
        this.crate = crate;
        for (ShopData data : shopManager.getShops()) {
            if (data.shopID() == shopID()) {
                this.data = data;
                break;
            }
        }
        sortedData = data.sorted().toList();
    }

    protected abstract ShopID shopID();

    @Override
    public String loreDirectoryName() {
        return "shop";
    }

    @Override
    public DisplaySettings displaySettings() {
        return new DisplaySettings(2, 9, 345, 342, 36, 36);
    }

    @Override
    public void cache() {
        for (ShopData shop : shopManager.getShops()) {
            for (ShopItem item : shop.sorted().toList()) {
                ItemStack stack = item.stack().clone();
                ItemBuilder itemBuilder = new ItemBuilder(stack);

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

    private BufferedImage cache(ItemBuilder itemBuilder) {
        ItemStack itemStack = itemBuilder.asItemStack();
        List<Component> temp = itemStack.getItemMeta().lore();
        temp.removeLast();
        itemBuilder.displayLore(temp);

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
            openMenu(b, MenuType.VOTE_SHOP, crate);
        });
        menu.addButton("mystic", 451, 231, 107, 40, b -> {
            Player player = b.player();
            player.playSound(ItemRepo.CLICK);
            openMenu(b, MenuType.MYSTIC_SHOP, crate);
        });
        menu.addButton("stellar", 558, 231, 107, 40, b -> {
            Player player = b.player();
            player.playSound(ItemRepo.CLICK);
            openMenu(b, MenuType.STELLAR_SHOP, crate);
        });


        menu.addButton("menu", 479, 412, 49, 32, b -> {
            Player player = b.player();
            player.playSound(ItemRepo.CLICK);
            openMenu(b, MenuType.GACHA, crate);
        });

        setItems(menu);
    }

    @Override
    public Stream<ItemStack> getItems() {
        return data.sorted().map(ShopItem::stack);
    }

    @Override
    public Consumer<ButtonClick> getClickAction(int index) {
        return buttonClick -> {
            Player player = buttonClick.player();
            shopManager.getLimitManager().getData(player, data.shopID(), sortedData.get(index), 1);
            buttonClick.menu().redraw(player);
        };
    }

    @Override
    public BufferedImage getHoverImage(Player player, int buttonIndex) {
        int id = sortedData.get(buttonIndex).id();
        int bought = platform.getBaseProfileManager().getPlayerBaseProfile(player.getName()).getShops().get(data.shopID()).getOrDefault(id, 0);
        return textureCache.get(data.shopID().name().hashCode() ^ id).get(bought);
    }

    @Override
    public void populate(MapMenu menu, Player player) {
        PlayerBaseProfile baseProfile = platform.getBaseProfileManager().getPlayerBaseProfile(player.getName());
        menu.setFieldValue(1, baseProfile.getMysticTokens());
        menu.setFieldValue(2, baseProfile.getStellarShards());
        menu.setFieldValue(3, baseProfile.getVoteTokens());
        menu.setFieldValue(4, baseProfile.getPremiumCurrency());
    }
}
