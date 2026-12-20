package com.badbones69.crazycrates.paper.commands.crates.types.custom;

import com.badbones69.crazycrates.paper.commands.crates.types.BaseCommand;
import dev.triumphteam.cmd.bukkit.annotation.Permission;
import dev.triumphteam.cmd.core.annotations.Command;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionDefault;

public class ResetShop extends BaseCommand {
    @Command("resetshop")
    @Permission(value = "crazycrates.command.admin.resetshop", def = PermissionDefault.OP)
    public void resetShop(Player player) {
        platform.getBaseProfileManager().getPlayerBaseProfile(player.getName()).resetShopLimits();
    }
}
