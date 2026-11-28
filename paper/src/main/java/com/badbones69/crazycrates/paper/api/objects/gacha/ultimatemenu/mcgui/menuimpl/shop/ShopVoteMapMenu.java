package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.shop;

import com.badbones69.crazycrates.paper.api.objects.gacha.enums.ShopID;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MapMenu;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.MenuType;
import org.bukkit.entity.Player;

public class ShopVoteMapMenu extends ShopBase {

    @Override
    public ShopID shopID() {
        return ShopID.VOTE_SHOP;
    }

    @Override
    public void build(MapMenu menu) {
        super.build(menu);
    }

    @Override
    public void populate(MapMenu menu, Player player) {
        super.populate(menu, player);
    }

    @Override
    public MenuType menuType() {
        return MenuType.VOTE_SHOP;
    }
}
