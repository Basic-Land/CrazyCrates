package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.shop;

import com.badbones69.crazycrates.paper.api.objects.Crate;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.ShopID;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopData;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MapMenu;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuType;
import org.bukkit.entity.Player;

import java.util.List;

public class ShopStellarMapMenu extends ShopBase {

    public ShopStellarMapMenu(Crate crate) {
        super(crate);
    }

    @Override
    public ShopID shopID() {
        return ShopID.STELLAR_SHOP;
    }

    @Override
    public MenuType menuType() {
        return MenuType.STELLAR_SHOP;
    }
}
