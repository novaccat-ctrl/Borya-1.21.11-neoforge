package com.borya.ai;

import com.borya.config.BoryaConfig;
import com.borya.entity.BoryaEntity;
import com.borya.memory.KnownLocation;
import com.borya.skills.SkillNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;
import java.util.List;

public final class PerceptionSystem {

    private WorldSnapshot cached = WorldSnapshot.empty(BlockPos.ZERO);
    private long lastScanTick = -1000L;

    public WorldSnapshot getOrRefresh(BoryaEntity borya, ServerLevel level, boolean force) {
        long gameTime = level.getGameTime();
        int interval = BoryaConfig.PERCEPTION_INTERVAL_TICKS.get();
        if (!force && (gameTime - this.lastScanTick) < interval) {
            return this.cached;
        }
        this.lastScanTick = gameTime;
        this.cached = scan(borya, level, gameTime);
        return this.cached;
    }

    public WorldSnapshot getCached() {
        return this.cached;
    }

    private WorldSnapshot scan(BoryaEntity borya, ServerLevel level, long gameTime) {
        BlockPos origin = borya.blockPosition();
        String dimensionId = level.dimension().identifier().toString();
        long dayTime = level.getDayTime() % 24000L;
        boolean isNight = dayTime >= 12541L && dayTime <= 23458L;
        boolean isRaining = level.isRaining();

        Holder<Biome> biomeHolder = level.getBiome(origin);
        String biomeId = biomeHolder.unwrapKey()
                .map(key -> key.identifier().toString())
                .orElse("unknown");

        Player owner = borya.getOwner();
        boolean ownerPresent = owner != null && owner.isAlive() && !owner.isSpectator() && owner.level() == level;
        BlockPos ownerPos = ownerPresent ? owner.blockPosition() : null;
        double distToOwner = ownerPresent ? borya.distanceTo(owner) : Double.MAX_VALUE;

        int radius = BoryaConfig.PERCEPTION_SCAN_RADIUS.get();
        if (borya.getSkills().isUnlocked(SkillNode.EXPLORE_PATHFINDER)) {
            radius = Math.min(24, radius + 4);
        }

        AABB entityBox = borya.getBoundingBox().inflate(radius, 6.0D, radius);
        List<Monster> monsters = level.getEntitiesOfClass(Monster.class, entityBox, Monster::isAlive);
        BlockPos nearestHostile = monsters.stream()
                .min(Comparator.comparingDouble(m -> m.distanceToSqr(borya)))
                .map(Monster::blockPosition)
                .orElse(null);

        BlockPos nearestItem = level.getEntitiesOfClass(ItemEntity.class, entityBox, item -> item.isAlive() && !item.getItem().isEmpty())
                .stream()
                .min(Comparator.comparingDouble(i -> i.distanceToSqr(borya)))
                .map(ItemEntity::blockPosition)
                .orElse(null);

        BlockPos nearestAnimal = level.getEntitiesOfClass(Animal.class, entityBox,
                        animal -> animal.isAlive() && animal.canFallInLove() && !animal.isBaby())
                .stream()
                .min(Comparator.comparingDouble(a -> a.distanceToSqr(borya)))
                .map(Animal::blockPosition)
                .orElse(null);

        BlockPos nearestBed = null;
        BlockPos nearestChest = null;
        BlockPos nearestWorkbench = null;
        BlockPos nearestCrop = null;
        BlockPos nearestOre = null;

        double bestBedSq = Double.MAX_VALUE;
        double bestChestSq = Double.MAX_VALUE;
        double bestBenchSq = Double.MAX_VALUE;
        double bestCropSq = Double.MAX_VALUE;
        double bestOreSq = Double.MAX_VALUE;

        int horizontal = Math.min(12, radius);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = -3; dy <= 4; dy++) {
            for (int dx = -horizontal; dx <= horizontal; dx++) {
                for (int dz = -horizontal; dz <= horizontal; dz++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    BlockState state = level.getBlockState(cursor);
                    if (state.isAir()) {
                        continue;
                    }
                    double dSq = origin.distSqr(cursor);

                    if (state.getBlock() instanceof BedBlock && dSq < bestBedSq) {
                        bestBedSq = dSq;
                        nearestBed = cursor.immutable();
                    } else if (state.getBlock() instanceof ChestBlock && dSq < bestChestSq) {
                        bestChestSq = dSq;
                        nearestChest = cursor.immutable();
                    } else if (state.is(Blocks.CRAFTING_TABLE) && dSq < bestBenchSq) {
                        bestBenchSq = dSq;
                        nearestWorkbench = cursor.immutable();
                    } else if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) && dSq < bestCropSq) {
                        bestCropSq = dSq;
                        nearestCrop = cursor.immutable();
                    } else if ((state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES)
                            || state.is(BlockTags.COPPER_ORES)) && dSq < bestOreSq) {
                        bestOreSq = dSq;
                        nearestOre = cursor.immutable();
                    }
                }
            }
        }

        if (nearestBed != null) {
            borya.getMemory().rememberLocation("BED", dimensionId, nearestBed, "Кровать", 10);
            if (borya.getMemory().getHome(dimensionId).isEmpty()) {
                borya.getMemory().rememberLocation("HOME", dimensionId, nearestBed, "Дом", 10);
                borya.getRelationships().onHomeEstablished();
            }
        }
        if (nearestChest != null) {
            borya.getMemory().rememberLocation("CHEST", dimensionId, nearestChest, "Сундук", 5);
        }
        if (nearestWorkbench != null) {
            borya.getMemory().rememberLocation("WORKBENCH", dimensionId, nearestWorkbench, "Верстак", 5);
        }
        if (nearestOre != null) {
            borya.getMemory().rememberLocation("MINE", dimensionId, nearestOre, "Рудная жила", 4);
        }

        boolean nearHome = borya.getMemory().getHome(dimensionId)
                .map(KnownLocation::toBlockPos)
                .map(home -> home.distSqr(origin) <= 144.0D)
                .orElse(false);

        double risk = borya.getLearning().getRegionRisk(origin);
        if (monsters.isEmpty() && risk > 0.0D) {
            borya.getLearning().decayDangerAt(origin);
        } else if (!monsters.isEmpty()) {
            borya.getLearning().recordDangerAt(origin);
        }

        var inv = borya.getBoryaInventory();
        return new WorldSnapshot(
                gameTime,
                isNight,
                isRaining,
                biomeId,
                dimensionId,
                origin,
                ownerPresent,
                ownerPos,
                distToOwner,
                borya.getHealth() / Math.max(1.0D, borya.getMaxHealth()),
                monsters.size(),
                nearestHostile,
                nearestBed,
                nearestChest,
                nearestWorkbench,
                nearestCrop,
                nearestOre,
                nearestItem,
                nearestAnimal,
                nearHome,
                inv.findBestFoodSlot(borya.getLearning()) >= 0,
                inv.hasPickaxe(),
                inv.hasWeapon(),
                inv.hasSeeds(),
                inv.hasAnimalFeed(),
                inv.isAlmostFull(),
                risk
        );
    }
}
