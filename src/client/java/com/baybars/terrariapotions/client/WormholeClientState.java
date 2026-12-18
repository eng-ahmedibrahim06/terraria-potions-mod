package com.baybars.terrariapotions.client;

import com.baybars.terrariapotions.wormhole.network.WormholeTargetPayload;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class WormholeClientState {
    private static final double CANCEL_THRESHOLD = 180.0;
    private static final float TRACKING_SMOOTHNESS = 0.45F;

    private static final double ZOOM_MIN_DISTANCE = 15.0;
    private static final double ZOOM_MAX_DISTANCE = 120.0;
    private static final float MAX_ZOOM_MULTIPLIER = 0.55F;
    private static final float ZOOM_SMOOTHNESS = 0.25F;

    private static boolean active = false;
    private static UUID targetUuid = null;
    private static Vec3 targetPos = Vec3.ZERO;
    private static double accumulatedMouseTurn = 0.0;
    private static float currentZoomMultiplier = 1.0F;

    public static void initialize() {
        ClientPlayNetworking.registerGlobalReceiver(WormholeTargetPayload.TYPE, (payload, _) ->
                updateFromPayload(payload)
        );

        ClientTickEvents.END_CLIENT_TICK.register(WormholeClientState::tickCameraTracking);

        ClientPlayConnectionEvents.DISCONNECT.register((_, _) -> {
            reset();
            currentZoomMultiplier = 1.0F;
        });
    }

    public static void updateFromPayload(WormholeTargetPayload payload) {
        boolean wasActive = active;
        UUID previousTarget = targetUuid;

        active = payload.isActive();
        if (active) {
            targetUuid = payload.getTargetUuid();
            targetPos = payload.getTargetPos();

            if (!wasActive || !targetUuid.equals(previousTarget)) {
                accumulatedMouseTurn = 0.0;
            }
        } else {
            reset();
        }
    }

    public static void reset() {
        active = false;
        targetUuid = null;
        targetPos = Vec3.ZERO;
        accumulatedMouseTurn = 0.0;
    }

    public static boolean isActive() {
        return active;
    }

    public static boolean isTargetEntity(Entity entity) {
        return active && entity instanceof Player && entity.getUUID().equals(targetUuid);
    }

    public static float getZoomMultiplier(Object entity) {
        if (currentZoomMultiplier < 0.999F && entity == Minecraft.getInstance().player) {
            return currentZoomMultiplier;
        }
        return 1.0F;
    }

    public static boolean handleMouseDelta(double deltaX, double deltaY) {
        if (!active) {
            return false;
        }

        accumulatedMouseTurn += Math.hypot(deltaX, deltaY);
        if (accumulatedMouseTurn >= CANCEL_THRESHOLD) {
            reset();
            return true;
        }
        return false;
    }

    public static void tickCameraTracking(Minecraft client) {
        if (!active || client.player == null || client.level == null) {
            currentZoomMultiplier = Mth.lerp(ZOOM_SMOOTHNESS, currentZoomMultiplier, 1.0F);
            if (Math.abs(currentZoomMultiplier - 1.0F) < 0.001F) {
                currentZoomMultiplier = 1.0F;
            }
            return;
        }

        accumulatedMouseTurn = Math.max(0.0, accumulatedMouseTurn - 15.0);

        Player targetEntity = (targetUuid != null) ? client.level.getPlayerByUUID(targetUuid) : null;
        Vec3 aimPos = (targetEntity != null) ? targetEntity.getEyePosition() : targetPos;

        Vec3 eyePos = client.player.getEyePosition();
        double dx = aimPos.x - eyePos.x;
        double dy = aimPos.y - eyePos.y;
        double dz = aimPos.z - eyePos.z;
        double horizontalDistSq = dx * dx + dz * dz;
        double horizontalDist = Math.sqrt(horizontalDistSq);
        double totalDistance = Math.sqrt(horizontalDistSq + dy * dy);

        double distanceFactor = Mth.clamp(
                (totalDistance - ZOOM_MIN_DISTANCE) / (ZOOM_MAX_DISTANCE - ZOOM_MIN_DISTANCE),
                0.0,
                1.0
        );
        float targetZoom = Mth.lerp((float) distanceFactor, 1.0F, MAX_ZOOM_MULTIPLIER);
        currentZoomMultiplier = Mth.lerp(ZOOM_SMOOTHNESS, currentZoomMultiplier, targetZoom);

        float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float targetPitch = Mth.clamp((float) (-Math.toDegrees(Math.atan2(dy, horizontalDist))), -90.0F, 90.0F);

        float currentYaw = client.player.getYRot();
        float currentPitch = client.player.getXRot();

        float nextYaw = currentYaw + Mth.wrapDegrees(targetYaw - currentYaw) * TRACKING_SMOOTHNESS;
        float nextPitch = Mth.lerp(TRACKING_SMOOTHNESS, currentPitch, targetPitch);

        client.player.setYRot(nextYaw);
        client.player.setXRot(nextPitch);
    }
}