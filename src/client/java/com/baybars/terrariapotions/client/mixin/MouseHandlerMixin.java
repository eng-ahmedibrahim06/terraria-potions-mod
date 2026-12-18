package com.baybars.terrariapotions.client.mixin;

import com.baybars.terrariapotions.client.WormholeClientState;
import com.baybars.terrariapotions.wormhole.network.WormholeActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @Shadow
    private double accumulatedDX;

    @Shadow
    private double accumulatedDY;

    @Shadow
    public abstract boolean isMouseGrabbed();

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void onWormholeScroll(long handle, double xoffset, double yoffset, CallbackInfo ci) {
        if (WormholeClientState.isActive() && yoffset != 0.0 && this.isMouseGrabbed()) {
            ClientPlayNetworking.send(yoffset < 0.0 ? WormholeActionPayload.CYCLE_NEXT : WormholeActionPayload.CYCLE_PREV);
            ci.cancel();
        }
    }

    @Inject(method = "turnPlayer", at = @At("HEAD"))
    private void onWormholeMouseTurn(double mousea, CallbackInfo ci) {
        if (WormholeClientState.isActive() && this.isMouseGrabbed()) {
            if (WormholeClientState.handleMouseDelta(this.accumulatedDX, this.accumulatedDY)) {
                ClientPlayNetworking.send(WormholeActionPayload.CANCEL);
            }
        }
    }
}