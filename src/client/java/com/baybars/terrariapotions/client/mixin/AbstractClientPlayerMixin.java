package com.baybars.terrariapotions.client.mixin;

import com.baybars.terrariapotions.client.WormholeClientState;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {

    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void applyWormholeZoom(boolean firstPerson, float effectScale, CallbackInfoReturnable<Float> cir) {
        float zoom = WormholeClientState.getZoomMultiplier(this);
        if (zoom < 0.999F) {
            cir.setReturnValue(cir.getReturnValue() * zoom);
        }
    }
}