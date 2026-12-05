package com.borya.interaction;

import com.borya.BoryaMod;
import com.borya.ai.decision.BoryaState;
import com.borya.ai.decision.GoalType;
import com.borya.config.BoryaConfig;
import com.borya.dialogue.DialogueContext;
import com.borya.entity.BoryaEntity;
import com.borya.entity.ModAttachments;
import com.borya.entity.ModEntities;
import com.borya.memory.BoryaWorldMemory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import java.util.Comparator;

public final class BoryaWorldEvents {

    private BoryaWorldEvents() {
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel playerLevel) || playerLevel.getServer() == null) {
            return;
        }

        playerLevel.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(64.0D),
                        b -> player.getUUID().equals(b.getOwnerUuid()))
                .forEach(b -> b.getRelationships().onReturnedAfterLongAbsence());

        if (!BoryaConfig.AUTO_SPAWN_ON_FIRST_JOIN.get()) {
            return;
        }

        ServerLevel overworld = playerLevel.getServer().overworld();
        if (Boolean.TRUE.equals(overworld.getData(ModAttachments.BORYA_WORLD_SPAWNED))) {
            return;
        }

        BlockPos spawnPos = findSafeSpawnPosNear(playerLevel, player.blockPosition());
        BoryaEntity borya = ModEntities.BORYA.get().create(playerLevel, EntitySpawnReason.EVENT);
        if (borya == null) {
            BoryaMod.LOGGER.warn("Failed to create BoryaEntity during first world join.");
            return;
        }

        borya.snapTo(
                spawnPos.getX() + 0.5D,
                spawnPos.getY(),
                spawnPos.getZ() + 0.5D,
                player.getYRot() + 180.0F,
                0.0F
        );
        borya.setOwnerUuid(player.getUUID());
        borya.setFollowing(true);
        borya.finalizeSpawn(
                playerLevel,
                playerLevel.getCurrentDifficultyAt(spawnPos),
                EntitySpawnReason.EVENT,
                null
        );

        if (playerLevel.addFreshEntity(borya)) {
            overworld.setData(ModAttachments.BORYA_WORLD_SPAWNED, true);
            borya.say(DialogueContext.Situation.FIRST_MEETING, "");
        }
    }

    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!event.getState().is(BlockTags.LOGS)) {
            return;
        }
        level.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(20.0D),
                        b -> player.getUUID().equals(b.getOwnerUuid())
                                && !b.isWaiting()
                                && !b.isUnconscious()
                                && b.getBoryaBrain().getCurrentState() != BoryaState.FLEEING)
                .stream()
                .min(Comparator.comparingDouble(b -> b.distanceToSqr(player)))
                .ifPresent(borya -> borya.getBoryaBrain().requestGoal(GoalType.CHOP_TREE));
    }

    public static void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        BlockState placed = event.getState();
        boolean houseBlock = placed.getBlock() instanceof BedBlock
                || placed.getBlock() instanceof ChestBlock
                || placed.is(Blocks.CRAFTING_TABLE)
                || placed.is(Blocks.FURNACE)
                || placed.is(BlockTags.PLANKS)
                || placed.is(BlockTags.DOORS);
        if (!houseBlock) {
            return;
        }
        level.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(24.0D),
                        b -> player.getUUID().equals(b.getOwnerUuid()) && !b.isUnconscious())
                .stream()
                .min(Comparator.comparingDouble(b -> b.distanceToSqr(player)))
                .ifPresent(borya -> {
                    var snap = borya.getBoryaBrain().getPerception().getOrRefresh(borya, level, true);
                    borya.getBoryaBrain().onOwnerPlacedBuildingBlock(snap.houseCozyScore());
                });
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        for (ServerLevel level : event.getServer().getAllLevels()) {
            BoryaWorldMemory worldMem = BoryaWorldMemory.get(level);
            for (var entity : level.getAllEntities()) {
                if (entity instanceof BoryaEntity borya) {
                    worldMem.saveArchive(borya.getUUID(), borya.getMemory(), borya.getLearning(), level.getGameTime());
                }
            }
        }
    }

    public static void onPlayerSleepCheck(CanContinueSleepingEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (player.getSleepTimer() == 5) {
            level.getEntitiesOfClass(BoryaEntity.class, new AABB(player.blockPosition()).inflate(32.0D),
                            b -> player.getUUID().equals(b.getOwnerUuid()))
                    .stream()
                    .findFirst()
                    .ifPresent(borya -> {
                        if (!borya.getBoryaBrain().isReadyToSleep()) {
                            player.displayClientMessage(Component.literal(
                                    "Боря ещё не отдыхает (" + borya.getBoryaBrain().getCurrentState().getRuTitle() + ")"
                            ), true);
                        }
                    });
        }
    }

    private static BlockPos findSafeSpawnPosNear(ServerLevel level, BlockPos origin) {
        int[][] offsets = {
                {2, 0}, {-2, 0}, {0, 2}, {0, -2},
                {2, 2}, {-2, 2}, {2, -2}, {-2, -2}
        };
        for (int[] offset : offsets) {
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos pos = origin.offset(offset[0], dy, offset[1]);
                BlockState feet = level.getBlockState(pos);
                BlockState head = level.getBlockState(pos.above());
                BlockState below = level.getBlockState(pos.below());
                if (feet.isAir() && head.isAir() && below.blocksMotion()) {
                    return pos;
                }
            }
        }
        return origin;
    }
}
