package com.baybars.terrariapotions.teleportation;

import com.baybars.terrariapotions.ModItems;
import com.baybars.terrariapotions.CommonPotion;
import com.baybars.terrariapotions.config.Config;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.NonNull;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class TeleportationPotionItem extends CommonPotion {
    private static final int MIN_RADIUS = Config.get().teleportMinRadius;
    private static final int MAX_RADIUS = Config.get().teleportMaxRadius;
    private static final int MAX_ATTEMPTS = 16; // may need changing
    private static final int PARTICLE_COLOR = 0x6611B9;

    private static final Map<UUID, SearchSession> ACTIVE_SEARCHES = new HashMap<>();

    private static final class SearchSession {
        final BlockPos origin;
        final InteractionHand hand;
        final int selectedSlot;
        int attempt = 0;

        SearchSession(BlockPos origin, InteractionHand hand, int selectedSlot) {
            this.origin = origin;
            this.hand = hand;
            this.selectedSlot = selectedSlot;
        }
    }

    public TeleportationPotionItem(Properties properties) {
        super(properties);
    }

    public static void initialize() {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, _, _, damageTaken, _) -> {
            if (entity instanceof ServerPlayer serverPlayer && damageTaken > 0.0F && Config.get().cancelOnDamage) {
                    ACTIVE_SEARCHES.remove(serverPlayer.getUUID());
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(TeleportationPotionItem::tickSearches);

        ServerPlayConnectionEvents.DISCONNECT.register((handler, _) ->
                ACTIVE_SEARCHES.remove(handler.getPlayer().getUUID())
        );
    }

    @Override
    public @NonNull InteractionResult use(@NonNull Level level, @NonNull Player player, @NonNull InteractionHand hand) {
        if (!level.isClientSide() && ACTIVE_SEARCHES.containsKey(player.getUUID())) {
            return InteractionResult.FAIL;
        }
        return super.use(level, player, hand);
    }

    @Override
    protected boolean onDrink(ItemStack itemStack, ServerLevel level, ServerPlayer player) {
        if (ACTIVE_SEARCHES.containsKey(player.getUUID())) {
            return false;
        }

        InteractionHand hand = player.getUsedItemHand();
        int selectedSlot = hand == InteractionHand.MAIN_HAND
                ? player.getInventory().getSelectedSlot()
                : -1;

        ACTIVE_SEARCHES.put(
                player.getUUID(),
                new SearchSession(player.blockPosition(), hand, selectedSlot)
        );
        return false;
    }

    private static void tickSearches(MinecraftServer server) {
        if (ACTIVE_SEARCHES.isEmpty()) {
            return;
        }

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        var iterator = ACTIVE_SEARCHES.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<UUID, SearchSession> entry = iterator.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive()) {
                iterator.remove();
                continue;
            }

            SearchSession session = entry.getValue();
            boolean scrolledAway = session.hand == InteractionHand.MAIN_HAND
                    && player.getInventory().getSelectedSlot() != session.selectedSlot;
            ItemStack heldStack = player.getItemInHand(session.hand);

            if (scrolledAway || !heldStack.is(ModItems.TELEPORTATION_POT)) {
                player.sendSystemMessage(Component.literal("Teleportation cancelled"), true);
                iterator.remove();
                continue;
            }

            String dots = ".".repeat((session.attempt % 3) + 1);
            player.sendSystemMessage(Component.literal("Searching" + dots), true);

            ServerLevel serverLevel = player.level();
            Vec3 destination = tryFindSingleLocation(serverLevel, session.origin, cursor);

            if (destination != null) {
                performTeleport(player, heldStack, PARTICLE_COLOR, () ->
                        player.teleportTo(destination.x, destination.y, destination.z)
                );
                consumeDelayedPotion(player, heldStack);
                iterator.remove();
                continue;
            }

            session.attempt++;
            if (session.attempt >= MAX_ATTEMPTS) {
                player.sendSystemMessage(Component.literal("No safe location found!"), true);
                iterator.remove();
            }
        }
    }

    private static Vec3 tryFindSingleLocation(ServerLevel level, BlockPos origin, BlockPos.MutableBlockPos cursor) {
        RandomSource random = level.getRandom();
        WorldBorder border = level.getWorldBorder();

        int minBorderX = Mth.floor(border.getMinX()) + 16;
        int maxBorderX = Mth.floor(border.getMaxX()) - 16;
        int minBorderZ = Mth.floor(border.getMinZ()) + 16;
        int maxBorderZ = Mth.floor(border.getMaxZ()) - 16;

        if (minBorderX >= maxBorderX || minBorderZ >= maxBorderZ) {
            return null;
        }

        double maxReachX = Math.max(Math.abs(origin.getX() - minBorderX), Math.abs(maxBorderX - origin.getX()));
        double maxReachZ = Math.max(Math.abs(origin.getZ() - minBorderZ), Math.abs(maxBorderZ - origin.getZ()));
        double maxPossibleRadius = Math.hypot(maxReachX, maxReachZ);
        int effectiveMinRadius = (int) Math.min(MIN_RADIUS, maxPossibleRadius * 0.5);

        if (effectiveMinRadius > MAX_RADIUS) {
            return null;
        }

        double angle = random.nextDouble() * Math.PI * 2.0;
        int distance = random.nextIntBetweenInclusive(effectiveMinRadius, MAX_RADIUS);
        int x = Mth.clamp(origin.getX() + Mth.floor(Math.cos(angle) * distance), minBorderX, maxBorderX);
        int z = Mth.clamp(origin.getZ() + Mth.floor(Math.sin(angle) * distance), minBorderZ, maxBorderZ);

        long dx = x - origin.getX();
        long dz = z - origin.getZ();
        if (dx * dx + dz * dz < (long) effectiveMinRadius * effectiveMinRadius) {
            return null;
        }

        int minY = level.getMinY() + 1;
        int logicalMaxY = level.getMinY() + level.dimensionType().logicalHeight() - 2;
        boolean hasSkyLight = level.dimensionType().hasSkyLight();

        level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));

        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        if (surfaceY <= minY || surfaceY > logicalMaxY) {
            return null;
        }

        cursor.set(x, surfaceY, z);

        if (hasSkyLight && !level.canSeeSky(cursor)) {
            return null;
        }

        if (isSafeStandingSpot(level, cursor)) {
            return new Vec3(x + 0.5, surfaceY, z + 0.5);
        }

        return null;
    }

    private static boolean isSafeStandingSpot(ServerLevel level, BlockPos.MutableBlockPos feetPos) {
        BlockState feetState = level.getBlockState(feetPos);
        if (!feetState.getCollisionShape(level, feetPos).isEmpty() || !feetState.getFluidState().isEmpty()) {
            return false;
        }

        feetPos.move(0, 1, 0);
        BlockState headState = level.getBlockState(feetPos);
        if (!headState.getCollisionShape(level, feetPos).isEmpty() || !headState.getFluidState().isEmpty()) {
            return false;
        }

        feetPos.move(0, -2, 0);
        BlockState floorState = level.getBlockState(feetPos);
        boolean solidFloor = !floorState.getCollisionShape(level, feetPos).isEmpty() && floorState.getFluidState().isEmpty();

        feetPos.move(0, 1, 0);
        return solidFloor;
    }
}