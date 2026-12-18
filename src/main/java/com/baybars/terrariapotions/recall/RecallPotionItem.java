package com.baybars.terrariapotions.recall;

import com.baybars.terrariapotions.CommonPotion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.portal.TeleportTransition;

public class RecallPotionItem extends CommonPotion {
    private static final int PARTICLE_COLOR = 0x47DAF8;

    public RecallPotionItem(Properties properties) {
        super(properties);
    }


    @Override
    protected boolean onDrink(ItemStack itemStack, ServerLevel level, ServerPlayer player) {
        TeleportTransition respawnPos = player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING);
        performTeleport(player, itemStack, PARTICLE_COLOR, () -> player.teleport(respawnPos));
        return true;
    }
}