package com.baybars.terrariapotions.wormhole;

import com.baybars.terrariapotions.ModItems;
import com.baybars.terrariapotions.CommonPotion;
import com.baybars.terrariapotions.config.Config;
import com.baybars.terrariapotions.wormhole.network.WormholeActionPayload;
import com.baybars.terrariapotions.wormhole.network.WormholeTargetPayload;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class WormholeManager {
    private static final Map<UUID, TargetingSession> SESSIONS = new HashMap<>();
    private static final int PARTICLE_COLOR = 0x0147D9;

    public static void initialize() {
        // TODO: implement 'Chat Heads' compatibility
        PayloadTypeRegistry.clientboundPlay().register(WormholeTargetPayload.TYPE, WormholeTargetPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(WormholeActionPayload.TYPE, WormholeActionPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(WormholeActionPayload.TYPE, (payload, context) -> {
            ServerPlayer player = context.player();
            switch (payload.action()) {
                case CYCLE_NEXT -> cycleTarget(player, 1);
                case CYCLE_PREV -> cycleTarget(player, -1);
                case CANCEL -> cancelTargeting(player, "Wormhole cancelled");
            }
        });

        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, _, _, damageTaken, _) -> {
            if (entity instanceof ServerPlayer serverPlayer && damageTaken > 0.0F && Config.get().cancelOnDamage) {
                cancelTargeting(serverPlayer, null);
            }
        });

        AttackBlockCallback.EVENT.register((player, _, _, _, _) -> handleWormholeAttack(player));
        AttackEntityCallback.EVENT.register((player, _, _, _, _) -> handleWormholeAttack(player));

        ServerTickEvents.END_SERVER_TICK.register(WormholeManager::tick);

        ServerPlayConnectionEvents.DISCONNECT.register((handler, _) ->
                removeSession(handler.getPlayer().getUUID())
        );
    }

    public static boolean isTargeting(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static void removeSession(UUID playerUuid) {
        SESSIONS.remove(playerUuid);
    }

    public static void startTargeting(ServerPlayer drinker, InteractionHand hand) {
        ServerLevel level = drinker.level();
        var validTargets = level.players().stream()
                .filter(candidate -> candidate != drinker && !candidate.isSpectator() && candidate.isAlive())
                .sorted(Comparator.comparingDouble(drinker::distanceToSqr))
                .toList();

        if (validTargets.isEmpty()) {
            SESSIONS.remove(drinker.getUUID());
            ServerPlayNetworking.send(drinker, WormholeTargetPayload.inactive());
            drinker.sendSystemMessage(Component.literal("No players found!"), true);
            return;
        }

        UUID[] targetUUIDs = new UUID[validTargets.size()];
        for (int i = 0; i < validTargets.size(); i++) {
            targetUUIDs[i] = validTargets.get(i).getUUID();
        }

        TargetingSession session = new TargetingSession(targetUUIDs, hand, drinker.isShiftKeyDown());
        SESSIONS.put(drinker.getUUID(), session);

        snapAndSyncTarget(drinker, session, validTargets.getFirst());
    }

    public static void cycleTarget(ServerPlayer drinker, int step) {
        TargetingSession session = SESSIONS.get(drinker.getUUID());
        if (session == null) {
            return;
        }

        UUID[] targets = session.getTargets();
        if (targets.length == 0) {
            cancelTargeting(drinker, "No valid targets remaining!");
            return;
        }

        ServerLevel level = drinker.level();
        for (int attempt = 0; attempt < targets.length; attempt++) {
            int nextIndex = Math.floorMod(session.getCurrentIndex() + step, targets.length);
            session.setCurrentIndex(nextIndex);

            if (level.getPlayerByUUID(targets[nextIndex]) instanceof ServerPlayer candidate
                    && isValidTarget(candidate, level)) {
                snapAndSyncTarget(drinker, session, candidate);
                return;
            }
        }

        cancelTargeting(drinker, "No valid targets remaining!");
    }

    public static void cancelTargeting(ServerPlayer drinker, @Nullable String reason) {
        if (SESSIONS.remove(drinker.getUUID()) != null) {
            ServerPlayNetworking.send(drinker, WormholeTargetPayload.inactive());
            if (reason != null) {
                drinker.sendSystemMessage(Component.literal(reason), true);
            }
        }
    }

    public static void confirmTeleport(ServerPlayer drinker) {
        TargetingSession session = SESSIONS.remove(drinker.getUUID());
        if (session == null) {
            return;
        }

        ServerPlayNetworking.send(drinker, WormholeTargetPayload.inactive());

        ItemStack heldStack = drinker.getItemInHand(session.getHand());
        if (!heldStack.is(ModItems.WORMHOLE_POT)) {
            drinker.sendSystemMessage(Component.literal("Wormhole cancelled"), true);
            return;
        }

        ServerLevel level = drinker.level();
        if (!(level.getPlayerByUUID(session.getCurrentTargetUuid()) instanceof ServerPlayer target)
                || !isValidTarget(target, level)) {
            drinker.sendSystemMessage(Component.literal("Target lost!"), true);
            return;
        }

        CommonPotion.performTeleport(drinker, heldStack, PARTICLE_COLOR, () ->
                drinker.teleportTo(target.getX(), target.getY(), target.getZ())
        );
        CommonPotion.consumeDelayedPotion(drinker, heldStack);

        drinker.sendSystemMessage(Component.literal("Teleported to " + target.getName().getString()), true);
    }

    public static void tick(MinecraftServer server) {
        var iterator = SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<UUID, TargetingSession> entry = iterator.next();
            ServerPlayer drinker = server.getPlayerList().getPlayer(entry.getKey());
            TargetingSession session = entry.getValue();

            if (drinker == null) {
                iterator.remove();
                continue;
            }

            if (!drinker.getItemInHand(session.getHand()).is(ModItems.WORMHOLE_POT)) {
                iterator.remove();
                ServerPlayNetworking.send(drinker, WormholeTargetPayload.inactive());
                drinker.sendSystemMessage(Component.literal("Wormhole cancelled"), true);
                continue;
            }

            boolean isSneaking = drinker.isShiftKeyDown();
            if (!session.wasSneaking() && isSneaking) {
                iterator.remove();
                ServerPlayNetworking.send(drinker, WormholeTargetPayload.inactive());
                drinker.sendSystemMessage(Component.literal("Wormhole cancelled"), true);
                continue;
            }
            session.setWasSneaking(isSneaking);

            ServerLevel level = drinker.level();
            if (!(level.getPlayerByUUID(session.getCurrentTargetUuid()) instanceof ServerPlayer target)
                    || !isValidTarget(target, level)) {
                iterator.remove();
                ServerPlayNetworking.send(drinker, WormholeTargetPayload.inactive());
                drinker.sendSystemMessage(Component.literal("Target lost!"), true);
                continue;
            }

            Vec3 targetEyePos = target.getEyePosition();
            if (!targetEyePos.equals(session.getLastSyncedPos())) {
                session.setLastSyncedPos(targetEyePos);
                ServerPlayNetworking.send(drinker, WormholeTargetPayload.active(target.getUUID(), targetEyePos));
            }

            if (server.getTickCount() % 20 == 0) {
                drinker.sendSystemMessage(Component.literal("Target: " + target.getName().getString()), true);
            }
        }
    }

    private static InteractionResult handleWormholeAttack(Player player) {
        if (player instanceof ServerPlayer serverPlayer && isTargeting(serverPlayer)) {
            confirmTeleport(serverPlayer);
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    private static void snapAndSyncTarget(ServerPlayer drinker, TargetingSession session, ServerPlayer target) {
        Vec3 eyePos = target.getEyePosition();
        drinker.lookAt(EntityAnchorArgument.Anchor.EYES, eyePos);
        session.setLastSyncedPos(eyePos);
        ServerPlayNetworking.send(drinker, WormholeTargetPayload.active(target.getUUID(), eyePos));
        drinker.sendSystemMessage(Component.literal("Target: " + target.getName().getString()), true);
        // TODO: rework the `sendSystemMessage` system to use enums
    }

    private static boolean isValidTarget(ServerPlayer target, ServerLevel level) {
        return target != null && !target.isRemoved() && target.isAlive() && !target.isSpectator() && target.level() == level;
    }
}