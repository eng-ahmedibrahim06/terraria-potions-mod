package com.baybars.terrariapotions.wormhole;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class TargetingSession {
    private final UUID[] targets;
    private final InteractionHand hand;
    private int currentIndex;
    private boolean wasSneaking;
    private Vec3 lastSyncedPos;

    public TargetingSession(UUID[] targets, InteractionHand hand, boolean wasSneaking) {
        this.targets = targets;
        this.hand = hand;
        this.currentIndex = 0;
        this.wasSneaking = wasSneaking;
        this.lastSyncedPos = null;
    }

    public UUID[] getTargets() {
        return targets;
    }

    public int getCurrentIndex() {
        return currentIndex;
    }

    public void setCurrentIndex(int currentIndex) {
        this.currentIndex = currentIndex;
    }

    public InteractionHand getHand() {
        return hand;
    }

    public boolean wasSneaking() {
        return wasSneaking;
    }

    public void setWasSneaking(boolean wasSneaking) {
        this.wasSneaking = wasSneaking;
    }

    public Vec3 getLastSyncedPos() {
        return lastSyncedPos;
    }

    public void setLastSyncedPos(Vec3 lastSyncedPos) {
        this.lastSyncedPos = lastSyncedPos;
    }

    public UUID getCurrentTargetUuid() {
        return targets[currentIndex];
    }
}