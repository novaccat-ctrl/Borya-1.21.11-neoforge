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
import net.neoforged.neoforge.network.PacketDistributor;
import com.borya.networking.BoryaSyncPayload;
import com.borya.ai.PerceptionSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.player.CanContinueSleepingEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.Comparator;
import java.util.Map;
import java.util.UUID;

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
                .forEach(b -> {
                    b.getRelationships().onReturnedAfterLongAbsence();
                    b.triggerHappyJump();
                    b.say(DialogueContext.Situation.LONG_ABSENCE_GREETING, "");
                });

        if (!BoryaConfig.AUTO_SPAWN_ON_FIRST_JOIN.get()) {
            return;
        }

        ServerLevel overworld = playerLevel.getServer().overworld();
        BoryaWorldMemory wm = BoryaWorldMemory.get(overworld);

        boolean hasAliveInWorld = false;
        for (ServerLevel lvl : playerLevel.getServer().getAllLevels()) {
            for (var e : lvl.getAllEntities()) {
                if (e instanceof BoryaEntity b && b.isAlive() && player.getUUID().equals(b.getOwnerUuid())) {
                    hasAliveInWorld = true;
                    break;
                }
            }
            if (hasAliveInWorld) break;
        }
        if (hasAliveInWorld || wm.hasCompanionRecord(player.getUUID())) {
            return;
        }

        BlockPos spawnPos = findSafeSpawnPosNear(playerLevel, player.blockPosition());
        BoryaEntity borya = ModEntities.BORYA.get().create(playerLevel, EntitySpawnReason.EVENT);
        if (borya == null) {
            BoryaMod.LOGGER.warn("Failed to create BoryaEntity during first player join.");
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
        borya.setCompanionName("Боря");
        borya.setFollowing(true);
        borya.finalizeSpawn(
                playerLevel,
                playerLevel.getCurrentDifficultyAt(spawnPos),
                EntitySpawnReason.EVENT,
                null
        );

        if (playerLevel.addFreshEntity(borya)) {
            overworld.setData(ModAttachments.BORYA_WORLD_SPAWNED, true);
            wm.saveOwnerBackup(player.getUUID(), borya, false, 0, 0L);
            borya.say(DialogueContext.Situation.FIRST_MEETING, "");
            PacketDistributor.sendToPlayer(player, BoryaSyncPayload.fromEntity(borya, true));
        }
    }

    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getTo() == Level.OVERWORLD && player.level() instanceof ServerLevel level) {
            level.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(64.0D),
                            b -> b.isAlive() && player.getUUID().equals(b.getOwnerUuid()))
                    .forEach(b -> {
                        b.triggerHappyJump();
                        b.say(DialogueContext.Situation.PORTAL_WELCOME_BACK, "");
                    });
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        ServerLevel overworld = server.overworld();
        long now = overworld.getGameTime();
        BoryaWorldMemory wm = BoryaWorldMemory.get(overworld);
        for (Map.Entry<String, BoryaWorldMemory.OwnerBackup> entry : wm.getOwnerBackupsSnapshot().entrySet()) {
            BoryaWorldMemory.OwnerBackup backup = entry.getValue();
            if (!backup.pendingRevive() || now < backup.reviveAtGameTime()) {
                continue;
            }
            try {
                UUID ownerUuid = UUID.fromString(entry.getKey());
                ServerPlayer owner = server.getPlayerList().getPlayer(ownerUuid);
                if (owner != null && owner.isAlive()) {
                    reviveForOwner(owner, backup);
                }
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    public static boolean reviveForOwner(ServerPlayer player, BoryaWorldMemory.OwnerBackup backup) {
        if (!(player.level() instanceof ServerLevel level)) {
            return false;
        }
        BoryaWorldMemory wm = BoryaWorldMemory.get(level);

        boolean alreadyHere = !level.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(96.0D),
                b -> b.isAlive() && player.getUUID().equals(b.getOwnerUuid())).isEmpty();
        if (alreadyHere) {
            wm.clearPendingRevive(player.getUUID());
            return false;
        }

        BlockPos targetOrigin = player.blockPosition();
        String dim = level.dimension().identifier().toString();
        var bedOpt = backup.memory().getBed(dim);
        if (bedOpt.isPresent()) {
            BlockPos bedPos = bedOpt.get().toBlockPos();
            if (bedPos.distSqr(player.blockPosition()) <= 4096.0D) {
                targetOrigin = bedPos;
            }
        }

        BlockPos spawnPos = findSafeSpawnPosNear(level, targetOrigin);
        BoryaEntity borya = ModEntities.BORYA.get().create(level, EntitySpawnReason.EVENT);
        if (borya == null) {
            return false;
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
        borya.setWaiting(false);
        borya.finalizeSpawn(level, level.getCurrentDifficultyAt(spawnPos), EntitySpawnReason.EVENT, null);
        borya.restoreFromBackup(backup);

        if (level.addFreshEntity(borya)) {
            wm.clearPendingRevive(player.getUUID());
            level.playSound(null, borya.getX(), borya.getY(), borya.getZ(),
                    SoundEvents.CAT_PURR, borya.getSoundSource(), 1.0F, 1.15F);
            player.displayClientMessage(Component.literal(
                    "§b[Боря]§r Мяу!.. Хорошо, что у котов девять жизней! (Потрачено жизней: "
                            + backup.livesUsed() + ")"
            ), false);
            return true;
        }
        return false;
    }

    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (event.getState().getBlock() instanceof BedBlock) {
            String dim = level.dimension().identifier().toString();
            level.getEntitiesOfClass(BoryaEntity.class, player.getBoundingBox().inflate(32.0D),
                            b -> b.isAlive() && player.getUUID().equals(b.getOwnerUuid()))
                    .forEach(borya -> borya.getMemory().getBed(dim).ifPresent(bed -> {
                        if (bed.toBlockPos().distSqr(event.getPos()) <= 2.25D) {
                            borya.onBedBroken(level, player);
                        }
                    }));
            return;
        }
        if (!event.getState().is(BlockTags.LOGS) || !PerceptionSystem.isNaturalTreeBase(level, event.getPos())) {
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
                    if (borya.getOwnerUuid() != null) {
                        int lives = worldMem.getOwnerBackup(borya.getOwnerUuid())
                                .map(BoryaWorldMemory.OwnerBackup::livesUsed).orElse(0);
                        worldMem.saveOwnerBackup(borya.getOwnerUuid(), borya, false, lives, 0L);
                    }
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
                            String dim = level.dimension().identifier().toString();
                            boolean hasBed = borya.getMemory().getBed(dim).isPresent();
                            borya.getBoryaBrain().requestGoal(hasBed ? GoalType.SLEEP_OR_REST : GoalType.RETURN_HOME_AND_REST);
                            player.displayClientMessage(Component.literal(
                                    "Боря идёт спать в свою кровать!"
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
