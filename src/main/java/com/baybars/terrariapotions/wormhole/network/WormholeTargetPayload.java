package com.baybars.terrariapotions.wormhole.network;

import com.baybars.terrariapotions.TerrariaPotions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

import java.util.UUID;

public class WormholeTargetPayload implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<WormholeTargetPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(TerrariaPotions.MOD_ID, "wormhole_target"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WormholeTargetPayload> CODEC =
            StreamCodec.of(WormholeTargetPayload::write, WormholeTargetPayload::read);

    private static final UUID EMPTY_UUID = new UUID(0L, 0L);
    private static final WormholeTargetPayload INACTIVE =
            new WormholeTargetPayload(false, EMPTY_UUID, 0.0, 0.0, 0.0);

    private final boolean active;
    private final UUID targetUuid;
    private final double x;
    private final double y;
    private final double z;

    public WormholeTargetPayload(boolean active, UUID targetUuid, double x, double y, double z) {
        this.active = active;
        this.targetUuid = targetUuid;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public static WormholeTargetPayload active(UUID targetUuid, Vec3 pos) {
        return new WormholeTargetPayload(true, targetUuid, pos.x, pos.y, pos.z);
    }

    public static WormholeTargetPayload inactive() {
        return INACTIVE;
    }

    private static void write(RegistryFriendlyByteBuf buf, WormholeTargetPayload payload) {
        buf.writeBoolean(payload.active);
        if (payload.active) {
            buf.writeUUID(payload.targetUuid);
            buf.writeDouble(payload.x);
            buf.writeDouble(payload.y);
            buf.writeDouble(payload.z);
        }
    }

    private static WormholeTargetPayload read(RegistryFriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        if (!active) {
            return INACTIVE;
        }
        UUID uuid = buf.readUUID();
        double x = buf.readDouble();
        double y = buf.readDouble();
        double z = buf.readDouble();
        return new WormholeTargetPayload(true, uuid, x, y, z);
    }

    @Override
    public @NonNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public boolean isActive() {
        return active;
    }

    public UUID getTargetUuid() {
        return targetUuid;
    }

    public Vec3 getTargetPos() {
        return new Vec3(x, y, z);
    }
}