package com.baybars.terrariapotions;

import com.baybars.terrariapotions.config.Config;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.NonNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static net.minecraft.util.Mth.floor;

public abstract class CommonPotion extends Item {
    private static final int PARTICLE_LIFESPAN_TICKS = 30;
    private static final int PARTICLE_AMOUNT = 20;
    private static final float PARTICLE_SCALE = 1.4F; // needs more in game testing to determine the best value

    private static final Map<UUID, ArrivalEffect> ACTIVE_ARRIVALS = new HashMap<>();

    private static final class ArrivalEffect {
        final int color;
        int remainingTicks;

        ArrivalEffect(int color, int remainingTicks) {
            this.color = color;
            this.remainingTicks = remainingTicks;
        }
    }

    protected CommonPotion(Properties properties) {
        super(properties);
    }

    public static void initialize() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, _, _, damageTaken, _) -> {
            if (Config.get().cancelOnDamage && entity instanceof ServerPlayer serverPlayer && damageTaken > 0.0F) {
                if (serverPlayer.isUsingItem() && serverPlayer.getUseItem().getItem() instanceof CommonPotion) {
                    serverPlayer.stopUsingItem();
                }
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(CommonPotion::tickArrivals);

        ServerPlayConnectionEvents.DISCONNECT.register((handler, _) ->
                ACTIVE_ARRIVALS.remove(handler.getPlayer().getUUID())
        );
    }

    @Override
    public @NonNull InteractionResult use(@NonNull Level level, @NonNull Player player, @NonNull InteractionHand hand) {
        if (!Config.get().isPotionEnabled(this)) {
            if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendSystemMessage(Component.literal("This item is disabled"), true);
            }
            return InteractionResult.FAIL;
        }
        return super.use(level, player, hand);
    }

    @Override
    public @NonNull ItemStack finishUsingItem(@NonNull ItemStack itemStack, @NonNull Level level, @NonNull LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof ServerPlayer serverPlayer) {
            if (!Config.get().isPotionEnabled(this)) {
                return itemStack;
            }
            if (Config.get().cancelOnDamage && serverPlayer.hurtTime > 0) {
                return itemStack;
            }
            if (!onDrink(itemStack, serverPlayer.level(), serverPlayer)) {
                return itemStack;
            }
        }
        return super.finishUsingItem(itemStack, level, entity);
    }

    protected abstract boolean onDrink(ItemStack itemStack, ServerLevel level, ServerPlayer player);

    public static void performTeleport(ServerPlayer player, ItemStack itemStack, int particleColor, Runnable teleportAction) {
        spawnTeleportParticles(player, particleColor, PARTICLE_AMOUNT);
        playTeleportSound(player);

        player.stopRiding();
        player.resetFallDistance();
        teleportAction.run();

        spawnTeleportParticles(player, particleColor, PARTICLE_AMOUNT);
        playTeleportSound(player);
        ACTIVE_ARRIVALS.put(player.getUUID(), new ArrivalEffect(particleColor, PARTICLE_LIFESPAN_TICKS));

        int cooldown = Config.get().cooldownTicks;
        if (cooldown > 0) {
            player.getCooldowns().addCooldown(itemStack, cooldown);
        }
    }

    private static void tickArrivals(MinecraftServer server) {
        if (ACTIVE_ARRIVALS.isEmpty()) {
            return;
        }

        var iterator = ACTIVE_ARRIVALS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, ArrivalEffect> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive()) {
                iterator.remove();
                continue;
            }

            ArrivalEffect effect = entry.getValue();
            if (effect.remainingTicks % 2 == 0) {
                spawnTeleportParticles(player, effect.color, floor((float) PARTICLE_AMOUNT / 2));
            }

            effect.remainingTicks--;
            if (effect.remainingTicks <= 0) {
                iterator.remove();
            }
        }
    }

    public static void spawnTeleportParticles(ServerPlayer player, int particleColor, int count) {
        // TODO: rework teleportation particles
        DustParticleOptions dust = new DustParticleOptions(particleColor, PARTICLE_SCALE);
        player.level().sendParticles(
                dust,
                player.getX(),
                player.getY() + 1.0,
                player.getZ(),
                count,
                0.45,
                0.85,
                0.45,
                0.05
        );
    }

    public static void playTeleportSound(ServerPlayer player) {
        player.level().playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.PLAYER_TELEPORT, // TODO: custom sounds
                SoundSource.PLAYERS,
                1.0F,
                1.0F
        );
    }

    public static void consumeDelayedPotion(ServerPlayer player, ItemStack heldStack) {
        if (!player.isCreative()) {
            heldStack.consume(1, player);
            if (Config.get().returnGlassBottle) {
                player.getInventory().placeItemBackInInventory(new ItemStack(Items.GLASS_BOTTLE), Prediction.SERVER_ONLY);
            }
        }
    }
}