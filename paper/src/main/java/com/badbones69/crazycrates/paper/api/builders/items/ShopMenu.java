package com.badbones69.crazycrates.paper.api.builders.items;

import com.badbones69.crazycrates.paper.api.builders.InventoryBuilder;
import com.badbones69.crazycrates.paper.api.objects.Crate;
import com.badbones69.crazycrates.paper.api.objects.gacha.data.PlayerBaseProfile;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.CurrencyType;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopData;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopItem;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopManager;
import com.badbones69.crazycrates.paper.api.objects.gacha.shop.ShopPurchase;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.ItemRepo;
import cz.basicland.blibs.spigot.utils.item.ItemUtils;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

public class ShopMenu extends InventoryBuilder {

    private final ShopManager shopManager;
    private final ShopData shopData;

    public ShopMenu(Crate crate, Player player, Component title, ShopManager shopManager, ShopData shopData) {
        super(crate, player, 54, title);
        this.shopManager = shopManager;
        this.shopData = shopData;
    }

    @Override
    public InventoryBuilder build() {
        return this;
    }

    @Override
    public void run(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof ShopMenu shopMenu)) return;

        e.setCancelled(true);
        int slot = e.getRawSlot();
        if (slot < 0) return;

        Player player = shopMenu.getPlayer();

        int shopID = switch (slot) {
            case 0, 1, 2 -> 0;
            case 3, 4, 5 -> 1;
            case 6, 7, 8 -> 2;
            default -> -1;
        };

        if (shopID != -1) {
            player.playSound(ItemRepo.CLICK);
            shopManager.openID(getCrate(), getPlayer(), shopID);
            return;
        }

        ItemStack item = e.getCurrentItem();

        if (slot >= 27 && slot < 45 && item != null) {
            ShopItem itemByPlace = shopData.getItemByPlace(slot - 27);
            CurrencyType type = itemByPlace.currencyType();
            if (type == null) {
                type = shopData.currencyType();
            }

            int amountBuy = e.isShiftClick() && itemByPlace.isUnlimited() ? 10 : 1;

            PlayerBaseProfile playerBaseProfile = platform.getBaseProfileManager().getPlayerBaseProfile(player.getName());
            int amount = itemByPlace.price() * amountBuy;

            if (playerBaseProfile.has(amount, type)) {
                ShopPurchase data = shopManager.getLimitManager().getData(player, shopData.shopID(), itemByPlace, amountBuy);

                if (data.isSuccess() || data.isUnlimited()) {
                    playerBaseProfile.remove(amount, type);
                    String crate = itemByPlace.crate();

                    if (crate == null) {
                        ItemUtils.giveOrDrop(player, itemByPlace.stack());
                    } else {
                        platform.getUserManager().addVirtualKeys(player.getUniqueId(), crate, amountBuy);
                    }

                    player.playSound(ItemRepo.CLICK);

                    shopManager.openShop(getCrate(), getPlayer(), shopData.shopID());
                } else if (data.isLimitReached()) {
                    player.sendRichMessage("<bold><red>Server </red></bold><bold><dark_gray>»</bold> <gray>Dosáhl jsi limitu pro tento předmět.");
                }
            } else {
                player.sendRichMessage("<bold><red>Server </red></bold><bold><dark_gray>»</bold> <gray>Nemáš dostatek měny na nákup tohoto předmětu.");
            }

            return;
        }

        if (slot == 49) {
            platform.getCrateManager().getDatabaseManager().getUltimateMenuManager().open(player, shopMenu.getCrate());
        }
    }
}
