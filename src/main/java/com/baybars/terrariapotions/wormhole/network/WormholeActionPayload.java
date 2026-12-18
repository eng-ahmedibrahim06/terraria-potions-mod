package com.baybars.terrariapotions.wormhole.network;

import com.baybars.terrariapotions.TerrariaPotions;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.NonNull;

public record WormholeActionPayload(Action action) implements CustomPacketPayload {
    public enum Action {
        CYCLE_NEXT,
        CYCLE_PREV,
        CANCEL
    }

    public static final WormholeActionPayload CYCLE_NEXT = new WormholeActionPayload(Action.CYCLE_NEXT);
    public static final WormholeActionPayload CYCLE_PREV = new WormholeActionPayload(Action.CYCLE_PREV);
    public static final WormholeActionPayload CANCEL = new WormholeActionPayload(Action.CANCEL);

    private static final Action[] ACTIONS = Action.values();

    public static final CustomPacketPayload.Type<WormholeActionPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(TerrariaPotions.MOD_ID, "wormhole_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, WormholeActionPayload> CODEC =
            StreamCodec.of(WormholeActionPayload::write, WormholeActionPayload::read);

    private static void write(RegistryFriendlyByteBuf buf, WormholeActionPayload payload) {
        buf.writeVarInt(payload.action.ordinal());
    }

    private static WormholeActionPayload read(RegistryFriendlyByteBuf buf) {
        int ordinal = buf.readVarInt();
        Action action = (ordinal >= 0 && ordinal < ACTIONS.length) ? ACTIONS[ordinal] : Action.CANCEL;
        return switch (action) {
            case CYCLE_NEXT -> CYCLE_NEXT;
            case CYCLE_PREV -> CYCLE_PREV;
            case CANCEL -> CANCEL;
        };
    }

    @Override
    public @NonNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}