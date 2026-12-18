package com.baybars.terrariapotions.wormhole;

import com.baybars.terrariapotions.CommonPotion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public class WormholePotionItem extends CommonPotion {
    public WormholePotionItem(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean onDrink(ItemStack itemStack, ServerLevel level, ServerPlayer player) {
        WormholeManager.startTargeting(player, player.getUsedItemHand());
        return false;
    }
}