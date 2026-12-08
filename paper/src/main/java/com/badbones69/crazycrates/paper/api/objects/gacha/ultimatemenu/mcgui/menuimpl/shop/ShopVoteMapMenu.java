package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.shop;

import com.badbones69.crazycrates.paper.api.objects.Crate;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.ShopID;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuType;

public class ShopVoteMapMenu extends ShopBase {

    public ShopVoteMapMenu(Crate crate) {
        super(crate);
    }

    @Override
    public ShopID shopID() {
        return ShopID.VOTE_SHOP;
    }

    @Override
    public MenuType menuType() {
        return MenuType.VOTE_SHOP;
    }
}
