package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.shop;

import com.badbones69.crazycrates.paper.api.objects.Crate;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.ShopID;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopData;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuType;

public class ShopMysticMapMenu extends ShopBase {

    public ShopMysticMapMenu(Crate crate) {
        super(crate);
    }

    @Override
    public ShopID shopID() {
        return ShopID.MYSTIC_SHOP;
    }

    @Override
    public MenuType menuType() {
        return MenuType.MYSTIC_SHOP;
    }
}
