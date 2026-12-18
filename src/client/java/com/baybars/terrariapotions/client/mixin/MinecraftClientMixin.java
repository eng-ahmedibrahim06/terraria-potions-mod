package com.baybars.terrariapotions.client.mixin;

import com.baybars.terrariapotions.client.WormholeClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MinecraftClientMixin {

    @Inject(method = "shouldEntityAppearGlowing", at = @At("RETURN"), cancellable = true)
    private void glowWormholeTarget(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && WormholeClientState.isTargetEntity(entity)) {
            cir.setReturnValue(true);
        }
    }
}