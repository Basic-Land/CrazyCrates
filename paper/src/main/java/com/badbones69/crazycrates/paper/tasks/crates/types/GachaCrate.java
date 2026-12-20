package com.badbones69.crazycrates.paper.tasks.crates.types;

import com.badbones69.crazycrates.paper.api.builders.CrateBuilder;
import com.badbones69.crazycrates.paper.api.objects.Crate;
import com.badbones69.crazycrates.paper.api.objects.Prize;
import com.badbones69.crazycrates.paper.api.objects.gacha.DatabaseManager;
import com.badbones69.crazycrates.paper.api.objects.gacha.data.CrateSettings;
import com.badbones69.crazycrates.paper.api.objects.gacha.data.PlayerBaseProfile;
import com.badbones69.crazycrates.paper.api.objects.gacha.data.PlayerProfile;
import com.badbones69.crazycrates.paper.api.objects.gacha.data.Result;
import com.badbones69.crazycrates.paper.api.objects.gacha.enums.GachaType;
import com.badbones69.crazycrates.paper.api.objects.gacha.gacha.GachaSystem;
import com.badbones69.crazycrates.paper.api.objects.gacha.ultimatemenu.ItemRepo;
import com.badbones69.crazycrates.paper.managers.BukkitUserManager;
import com.badbones69.crazycrates.paper.managers.events.enums.EventType;
import com.badbones69.crazycrates.paper.tasks.crates.CrateManager;
import com.badbones69.crazycrates.paper.tasks.crates.types.roulette.RouletteStandard;
import com.badbones69.crazycrates.paper.utils.MiscUtils;
import com.ryderbelserion.fusion.paper.builders.items.types.custom.CustomBuilder;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemType;
import org.jetbrains.annotations.NotNull;
import us.crazycrew.crazycrates.api.enums.types.KeyType;

import java.util.ArrayList;
import java.util.List;

public class GachaCrate extends CrateBuilder {
    private final DatabaseManager playerDataManager = crateManager.getDatabaseManager();
    private final GachaSystem gachaSystem = crateManager.getGachaSystem();

    public GachaCrate(Crate crate, Player player, int size) {
        super(crate, player, player.getLocation(), size);
    }

    @Override
    public void open(@NotNull KeyType type, boolean checkHand, boolean isSilent, int amount_, EventType eventType) {
        Player player = getPlayer();
        boolean sneak = player.isSneaking();
        int amount = sneak ? 10 : 1;

        if (isCrateEventValid(type, checkHand, isSilent, amount, eventType)) {
            return;
        }

        String playerName = player.getName();
        CrateSettings crateSettings = playerDataManager.getCrateSettings(getCrate().getFileName());

        PlayerProfile playerProfile = playerDataManager.getPlayerProfile(playerName, crateSettings, false);
        PlayerBaseProfile baseProfile = platform.getBaseProfileManager().getPlayerBaseProfile(playerName);

        String chosenReward = playerProfile.getChosenReward();
        GachaType gachaType = crateSettings.getGachaType();

        if (!gachaType.equals(GachaType.NORMAL) && (chosenReward == null || chosenReward.isEmpty())) {
            player.sendMessage("<red>You have not chosen a reward yet. Please choose a reward using menu");
            cacheManager.removeActiveCrate(player.getUniqueId());
            return;
        }

        boolean keyCheck = this.userManager.takeKeys(player.getUniqueId(), getCrate().getFileName(), type, amount, checkHand);

        if (!keyCheck) {
            //MiscUtils.failedToTakeKey(player, getCrate().getFileName());
            cacheManager.removeActiveCrate(player.getUniqueId());
            return;
        }

        List<Result> items = new ArrayList<>(amount);

        Prize prize = crateSettings.findLegendary(chosenReward);

        if (prize == null && !gachaType.equals(GachaType.NORMAL)) {
            throw new IllegalStateException("Chosen reward not found");
        }

        int stellarShards = 0;
        int mysticTokens = 0;

        while (amount-- > 0) {
            Result result = switch (gachaType) {
                case NORMAL -> gachaSystem.roll(playerProfile, crateSettings);
                case FATE_POINT -> gachaSystem.rollWithFatePoint(playerProfile, crateSettings, prize);
                case OVERRIDE -> gachaSystem.rollOverrideSet(playerProfile, crateSettings, prize);
            };

            stellarShards += result.getStellar();
            mysticTokens += result.getMystic();

            items.add(result);
        }

        baseProfile.addMysticTokens(mysticTokens);
        baseProfile.addStellarShards(stellarShards);

        setItem(37, ItemRepo.BORDER.asItemStack());
        setItem(8, new CustomBuilder(ItemType.PLAYER_HEAD.createItemStack()).withDisplayName("<green>Skip").setCustomModelData(1000002).asItemStack());

        addCrateTask(new RouletteStandard(this, items, sneak).runAtFixedRate(1, 2));

        playerDataManager.savePlayerProfile(playerName, crateSettings, playerProfile);
    }

    @Override
    public void run() {

    }
}
