package com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui;

import com.badbones69.crazycrates.paper.api.objects.Crate;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.EmptyMapMenu;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.GachaMapMenuContent;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.preview.PreviewMapMenu;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.preview.PreviewMenuCommon;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.shop.ShopMysticMapMenu;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.shop.ShopStellarMapMenu;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.mcgui.menuimpl.shop.ShopVoteMapMenu;
import org.bukkit.entity.Player;

import java.util.function.BiFunction;

public enum MenuType {
    GACHA((_, _) -> new GachaMapMenuContent()),
    VOTE_SHOP((_, crate) -> new ShopVoteMapMenu(crate)),
    MYSTIC_SHOP((_, crate) -> new ShopMysticMapMenu(crate)),
    STELLAR_SHOP((_, crate) -> new ShopStellarMapMenu(crate)),
    EMPTY((_, _) -> new EmptyMapMenu()),
    PREVIEW((_, crate) -> new PreviewMapMenu(crate)),
    PREVIEW_COMMON(PreviewMenuCommon::new);

    private final BiFunction<Player, Crate, MCGUIContent> factory;

    MenuType(BiFunction<Player, Crate, MCGUIContent> factory) {
        this.factory = factory;
    }

    public MCGUIContent create(Player player, Crate crate) {
        return factory.apply(player, crate);
    }

    public MCGUIContent getMenu() {
        return factory.apply(null, null);
    }
}
