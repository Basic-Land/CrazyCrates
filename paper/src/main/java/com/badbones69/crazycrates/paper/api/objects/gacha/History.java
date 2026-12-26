package com.badbones69.crazycrates.paper.api.objects.gacha;

import com.badbones69.crazycrates.paper.CrazyCrates;
import com.badbones69.crazycrates.paper.api.objects.Prize;
import com.badbones69.crazycrates.paper.api.objects.gacha.data.CrateSettings;
import com.badbones69.crazycrates.paper.api.objects.gacha.data.PlayerProfile;
import com.badbones69.crazycrates.paper.api.objects.gacha.data.RaritySettings;
import com.badbones69.crazycrates.paper.api.objects.gacha.data.Result;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.GachaType;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.Rarity;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.ResultType;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.Table;
import com.badbones69.crazycrates.paper.api.objects.gacha.util.HSLColor;
import com.badbones69.crazycrates.paper.api.objects.gacha.util.Pair;
import cz.basicland.blibs.spigot.utils.Pages;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.json.JSONComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.text.SimpleDateFormat;
import java.util.*;

public class History extends Pages<Result> {
    private static final DatabaseManager playerDataManager = CrazyCrates.getPlugin().getPlatform().getCrateManager().getDatabaseManager();
    private final CrateSettings crateSettings;
    private static final TextColor color = TextColor.fromHexString("#de7a00");
    private static final SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss");

    private History(List<Result> results, CrateSettings crateSettings) {
        super(results, 5);
        this.crateSettings = crateSettings;
    }

    public static void sendHistory(Audience player, String name, int page, CrateSettings crateSettings) {
        sendHistory(player, name, page, crateSettings, null);
    }

    public static void sendHistory(Audience player, String target, int pageNumber, CrateSettings crateSettings, String type) {
        PlayerProfile profile = playerDataManager.getPlayerProfile(target, crateSettings, true);

        if (profile == null) {
            player.sendMessage(Component.text("Hráč " + target + " nemá žádnou historii otevření " + crateSettings.getCrateName() + " crate", NamedTextColor.RED));
            return;
        }

        List<Result> historyList = profile.getHistory();
        if (type != null) {
            historyList = new ArrayList<>(historyList);
            historyList.removeIf(result -> !result.getRarity().name().equalsIgnoreCase(type));
        }

        new History(historyList, crateSettings).send(player, pageNumber);
    }

    public static void sendPity(Player player, String target, CrateSettings crateSettings) {
        PlayerProfile profile = playerDataManager.getPlayerProfile(target, crateSettings, true);

        if (profile == null) {
            player.sendMessage(Component.text("Hráč " + target + " nemá žádnou historii otevření " + crateSettings.getCrateName() + " crate", NamedTextColor.RED));
            return;
        }

        Component header = Component.newline()
                .append(Component.text("Pity pro ", NamedTextColor.GRAY))
                .append(Component.text(crateSettings.getCrateName(), NamedTextColor.AQUA))
                .append(Component.text(" crate", NamedTextColor.GRAY))
                .appendNewline();
        player.sendMessage(header);

        crateSettings.getRarityMap().keySet().forEach(rarity -> {
            Pair<Integer, ResultType> pair = profile.getPity(rarity);
            int pity = pair.first();
            ResultType won5050 = pair.second();
            int color = getColor(pity);

            Component component = Component.text(rarity.name(), rarity.getColor())
                    .append(Component.text(" pity: ", NamedTextColor.GRAY))
                    .append(Component.text(pity, TextColor.color(color)))
                    .append(Component.text(" last 50/50: ", NamedTextColor.GRAY))
                    .append(Component.text(won5050.name(), won5050.getColor()));
            player.sendMessage(component);
        });
    }

    @Override
    public Component getHeader(int i, int i1) {
        return Component.text()
                .appendNewline()
                .append(Component.text("Historie otevření ", color))
                .append(Component.text(crateSettings.getCrateName(), NamedTextColor.AQUA))
                .append(Component.text(" crate", color))
                .appendNewline()
                .build();
    }

    @Override
    public Component format(Result entry, int i) {
        Rarity rarity = entry.getRarity();

        return Component.text("» ", NamedTextColor.DARK_GRAY, TextDecoration.BOLD)
                .append(JSONComponentSerializer.json().deserialize(entry.getItemName()).hoverEvent(getHover(entry, rarity, crateSettings)))
                .append(Component.text(" - ", NamedTextColor.GRAY)
                        .append(Component.text(rarity.name(), rarity.getColor()).hoverEvent(HoverEvent.showText(getHoverText(entry, crateSettings)))));
    }

    @Override
    public Component emptyListMessage() {
        return Component.text("Nemáte žádnou historii otevření " + crateSettings.getCrateName() + " crate", NamedTextColor.RED);
    }

    @Override
    protected Component getPreviousButton(boolean b) {
        return Component.text("<<<<", NamedTextColor.DARK_GRAY, TextDecoration.BOLD).hoverEvent(Component.text("Předchozí stránka", NamedTextColor.GRAY));
    }

    @Override
    protected Component getNextButton(boolean b) {
        return Component.text(">>>>", NamedTextColor.DARK_GRAY, TextDecoration.BOLD).hoverEvent(Component.text("Další stránka", NamedTextColor.GRAY));
    }

    @Override
    protected Component getPageInfo(int page, int maxPage) {
        return Component.text(" Strana " + page + "/" + maxPage + " ", color);
    }

    private @NotNull HoverEvent<HoverEvent.ShowItem> getHover(Result history, Rarity rarity, CrateSettings crateSettings) {
        Set<Prize> items = crateSettings.getGachaType().equals(GachaType.OVERRIDE) ? crateSettings.getBoth(rarity) : new HashSet<>(history.isWon5050() ? crateSettings.getLimited() : crateSettings.getStandard());
        items.removeIf(item -> item.getRarity() != rarity || !item.getSectionName().equals(history.getRewardName()));

        ItemStack item = items.stream().findFirst().map(Prize::getDisplayItem).orElse(null);
        if (item == null) {
            String[] split = history.getRewardName().split("_");
            int id = Integer.parseInt(split[0]);

            item = playerDataManager.getItemManager().getItemFromCache(id, Table.ALL_ITEMS);
            if (item == null) {
                throw new NullPointerException("Item with rewardName: " + history.getRewardName() + " does not exist, rarity: " + rarity + " 5050: " + history.isWon5050());
            }
        }

        return item.asHoverEvent();
    }

    private Component getHoverText(Result history, CrateSettings crateSettings) {
        RaritySettings raritySettings = crateSettings.getRarityMap().get(history.getRarity());

        int color = getColor(history.getPity());
        ResultType won5050 = history.getWon5050();

        return Component.text()
                .append(Component.text("- čas: ", NamedTextColor.GRAY)
                        .append(Component.text(dateFormat.format(history.getTimestamp()), NamedTextColor.GOLD)))
                .appendNewline()
                .append(Component.text("- pity: ", NamedTextColor.GRAY)
                        .append(Component.text(history.getPity(), TextColor.color(color))))
                .append(raritySettings.is5050Enabled() ?
                        Component.newline().append(Component.text("- 50/50: ", NamedTextColor.GRAY))
                                .append(Component.text(won5050.name(), won5050.getColor())) :
                        Component.empty())
                .build();
    }

    private static int getColor(int pity) {
        float hue = 119.978f - (1.33345f * pity);
        return new HSLColor(hue, 100f, 60f).getRGB().getRGB();
    }
}
