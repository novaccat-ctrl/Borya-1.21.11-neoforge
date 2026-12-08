package com.borya.ai;

import com.borya.config.BoryaConfig;
import com.borya.entity.BoryaEntity;
import com.borya.memory.KnownLocation;
import com.borya.skills.SkillNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.phys.Vec3;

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
        boolean isThundering = level.isThundering();

        Holder<Biome> biomeHolder = level.getBiome(origin);
        String biomeId = biomeHolder.unwrapKey()
                .map(key -> key.identifier().toString())
                .orElse("unknown");

        Player owner = borya.getOwner();
        boolean ownerPresent = owner != null && owner.isAlive() && !owner.isSpectator() && owner.level() == level;
        BlockPos ownerPos = ownerPresent ? owner.blockPosition() : null;
        double distToOwner = ownerPresent ? borya.distanceTo(owner) : Double.MAX_VALUE;

        boolean ownerLookingAtBorya = false;
        boolean ownerEatingNearby = false;
        boolean ownerCrouching = false;
        boolean ownerSleeping = ownerPresent && owner.isSleeping();
        boolean ownerHungry = ownerPresent && owner.getFoodData().getFoodLevel() <= 14 && distToOwner <= 10.0D;
        if (ownerPresent && distToOwner <= 6.5D) {
            Vec3 toBorya = borya.getEyePosition().subtract(owner.getEyePosition()).normalize();
            ownerLookingAtBorya = owner.getLookAngle().normalize().dot(toBorya) > 0.96D;
            ownerEatingNearby = owner.isUsingItem() && owner.getUseItem().get(DataComponents.FOOD) != null;
            ownerCrouching = owner.isCrouching();
        }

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

        boolean dangerBeeOrTnt = false;
        boolean lightningNearby = false;
        boolean creeperOrSpiderNearby = false;
        String wildlifeKind = null;
        for (Entity e : level.getEntities(borya, entityBox)) {
            EntityType<?> type = e.getType();
            if (type == EntityType.LIGHTNING_BOLT) {
                lightningNearby = true;
            } else if (type == EntityType.CREEPER || type == EntityType.SPIDER || type == EntityType.CAVE_SPIDER) {
                creeperOrSpiderNearby = true;
            }
            if (type == EntityType.TNT) {
                dangerBeeOrTnt = true;
                nearestHostile = e.blockPosition();
            } else if (type == EntityType.BEE && e.distanceToSqr(borya) <= 49.0D) {
                dangerBeeOrTnt = true;
                if (nearestHostile == null) nearestHostile = e.blockPosition();
                wildlifeKind = "bee";
            } else if (wildlifeKind == null && e.distanceToSqr(borya) <= 64.0D) {
                if (type == EntityType.OCELOT || type == EntityType.CAT) wildlifeKind = "ocelot";
                else if (type == EntityType.COW) wildlifeKind = "cow";
                else if (type == EntityType.CHICKEN) wildlifeKind = "chicken";
                else if (type == EntityType.SHEEP) wildlifeKind = "sheep";
                else if (type == EntityType.PIG) wildlifeKind = "pig";
                else if (type == EntityType.HORSE) wildlifeKind = "horse";
            }
        }

        BlockPos nearestItem = level.getEntitiesOfClass(ItemEntity.class, entityBox, item -> item.isAlive() && !item.getItem().isEmpty())
                .stream()
                .min(Comparator.comparingDouble(i -> i.distanceToSqr(borya)))
                .map(ItemEntity::blockPosition)
                .orElse(null);

        BlockPos nearestFoodAnimal = level.getEntitiesOfClass(Animal.class, entityBox,
                        a -> a.isAlive() && !a.isBaby() && (a.getType() == EntityType.COW
                                || a.getType() == EntityType.PIG
                                || a.getType() == EntityType.SHEEP
                                || a.getType() == EntityType.CHICKEN))
                .stream()
                .min(Comparator.comparingDouble(a -> a.distanceToSqr(borya)))
                .map(Animal::blockPosition)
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
        BlockPos nearestLog = null;
        BlockPos nearestFlower = null;

        double bestBedSq = Double.MAX_VALUE;
        double bestChestSq = Double.MAX_VALUE;
        double bestBenchSq = Double.MAX_VALUE;
        double bestCropSq = Double.MAX_VALUE;
        double bestOreScore = -1.0D;
        double bestLogSq = Double.MAX_VALUE;
        ItemStack bestPick = findBestPickaxe(borya);
        double bestFlowerSq = Double.MAX_VALUE;

        boolean hasDoor = false;
        boolean netherPortalNearby = false;
        boolean hasFurnace = false;
        boolean hasTorch = false;
        int wallBlocks = 0;

        int horizontal = Math.min(12, radius);
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = -3; dy <= 5; dy++) {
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
                    } else if (isSupportedOre(state) && canBreakOre(bestPick, state)) {
                        double oreScore = getOrePriority(state) - Math.sqrt(dSq) * 1.2D;
                        if (oreScore > bestOreScore) {
                            bestOreScore = oreScore;
                            nearestOre = cursor.immutable();
                        }
                    } else if (state.is(BlockTags.LOGS) && dSq < bestLogSq && isNaturalTreeBase(level, cursor)) {
                        bestLogSq = dSq;
                        nearestLog = cursor.immutable();
                    } else if (state.is(BlockTags.FLOWERS) && dSq <= 36.0D && dSq < bestFlowerSq) {
                        bestFlowerSq = dSq;
                        nearestFlower = cursor.immutable();
                    }

                    if (state.is(Blocks.NETHER_PORTAL) && dSq <= 64.0D) netherPortalNearby = true;
                    if (dSq <= 49.0D) {
                        if (state.is(BlockTags.DOORS)) hasDoor = true;
                        if (state.is(Blocks.FURNACE) || state.is(Blocks.BLAST_FURNACE)) hasFurnace = true;
                        if (state.is(Blocks.TORCH) || state.is(Blocks.WALL_TORCH) || state.is(Blocks.LANTERN)) hasTorch = true;
                        if (dy >= 0 && dy <= 3 && (state.is(BlockTags.PLANKS) || state.is(Blocks.COBBLESTONE))) {
                            wallBlocks++;
                        }
                    }
                }
            }
        }

        int cozyScore = Math.min(25, wallBlocks / 2)
                + (nearestBed != null ? 25 : 0)
                + (nearestChest != null ? 15 : 0)
                + (nearestWorkbench != null ? 10 : 0)
                + (hasFurnace ? 10 : 0)
                + (hasDoor ? 10 : 0)
                + (hasTorch ? 5 : 0);

        if (nearestBed != null && cozyScore >= 40) {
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
                isThundering,
                biomeId,
                dimensionId,
                origin,
                ownerPresent,
                ownerPos,
                distToOwner,
                ownerLookingAtBorya,
                ownerEatingNearby,
                ownerCrouching,
                ownerSleeping,
                ownerHungry,
                borya.getHealth() / Math.max(1.0D, borya.getMaxHealth()),
                monsters.size(),
                dangerBeeOrTnt,
                lightningNearby,
                netherPortalNearby,
                creeperOrSpiderNearby,
                nearestHostile,
                nearestBed,
                nearestChest,
                nearestWorkbench,
                nearestCrop,
                nearestOre,
                nearestLog,
                nearestFlower,
                nearestItem,
                nearestAnimal,
                nearestFoodAnimal,
                wildlifeKind,
                nearHome,
                cozyScore,
                inv.findBestFoodSlot(borya.getLearning()) >= 0,
                inv.hasPickaxe(),
                inv.hasAxe(),
                inv.hasWeapon(),
                inv.hasSeeds(),
                inv.hasAnimalFeed(),
                inv.isAlmostFull(),
                risk
        );
    }

    public static boolean isNaturalTreeBase(Level level, BlockPos logPos) {
        if (!level.getBlockState(logPos).is(BlockTags.LOGS)) {
            return false;
        }
        BlockPos base = logPos;
        for (int i = 0; i < 6 && level.getBlockState(base.below()).is(BlockTags.LOGS); i++) {
            base = base.below();
        }
        BlockState ground = level.getBlockState(base.below());
        boolean naturalGround = ground.is(BlockTags.DIRT)
                || ground.is(Blocks.GRASS_BLOCK)
                || ground.is(Blocks.MOSS_BLOCK)
                || ground.is(Blocks.PODZOL)
                || ground.is(Blocks.MYCELIUM)
                || ground.is(Blocks.MUD);
        return naturalGround && isSafeNaturalLog(level, base);
    }

    public static boolean isSafeNaturalLog(Level level, BlockPos logPos) {
        if (!level.getBlockState(logPos).is(BlockTags.LOGS)) {
            return false;
        }
        boolean hasNaturalLeaves = false;
        for (int dy = 1; dy <= 10; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockState s = level.getBlockState(logPos.offset(dx, dy, dz));
                    if (s.is(BlockTags.LEAVES)) {
                        if (!(s.getBlock() instanceof LeavesBlock) || !s.getValue(LeavesBlock.PERSISTENT)) {
                            hasNaturalLeaves = true;
                        }
                    }
                }
            }
        }
        if (!hasNaturalLeaves) {
            return false;
        }
        for (int dy = -1; dy <= 5; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    BlockState adj = level.getBlockState(logPos.offset(dx, dy, dz));
                    if (isBuildingBlock(adj)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean isBuildingBlock(BlockState state) {
        return state.is(BlockTags.PLANKS)
                || state.is(BlockTags.FENCES)
                || state.is(BlockTags.FENCE_GATES)
                || state.is(BlockTags.DOORS)
                || state.is(BlockTags.BEDS)
                || state.is(BlockTags.WOODEN_STAIRS)
                || state.is(BlockTags.WOODEN_SLABS)
                || state.is(BlockTags.STONE_BRICKS)
                || state.is(Blocks.COBBLESTONE)
                || state.is(Blocks.GLASS)
                || state.is(Blocks.GLASS_PANE)
                || state.is(Blocks.CHEST)
                || state.is(Blocks.FURNACE)
                || state.is(Blocks.CRAFTING_TABLE)
                || state.is(Blocks.TORCH)
                || state.is(Blocks.WALL_TORCH)
                || state.is(Blocks.LANTERN);
    }

    private static ItemStack findBestPickaxe(BoryaEntity borya) {
        ItemStack best = borya.getMainHandItem().is(ItemTags.PICKAXES) ? borya.getMainHandItem() : ItemStack.EMPTY;
        float bestSpeed = best.isEmpty() ? 0.0F : best.getDestroySpeed(Blocks.IRON_ORE.defaultBlockState());
        var inv = borya.getBoryaInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack s = inv.getItem(i);
            if (!s.isEmpty() && s.is(ItemTags.PICKAXES)) {
                float sp = s.getDestroySpeed(Blocks.IRON_ORE.defaultBlockState());
                if (sp > bestSpeed) {
                    bestSpeed = sp;
                    best = s;
                }
            }
        }
        return best;
    }

    private static boolean isSupportedOre(BlockState state) {
        return state.is(BlockTags.DIAMOND_ORES)
                || state.is(BlockTags.EMERALD_ORES)
                || state.is(BlockTags.GOLD_ORES)
                || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.LAPIS_ORES)
                || state.is(BlockTags.REDSTONE_ORES)
                || state.is(BlockTags.COAL_ORES)
                || state.is(BlockTags.COPPER_ORES);
    }

    private static boolean canBreakOre(ItemStack pick, BlockState state) {
        if (pick.isEmpty()) {
            return false;
        }
        return !state.requiresCorrectToolForDrops() || pick.isCorrectToolForDrops(state);
    }

    private static double getOrePriority(BlockState state) {
        if (state.is(BlockTags.DIAMOND_ORES)) return 100.0D;
        if (state.is(BlockTags.EMERALD_ORES)) return 95.0D;
        if (state.is(BlockTags.GOLD_ORES)) return 80.0D;
        if (state.is(BlockTags.IRON_ORES)) return 70.0D;
        if (state.is(BlockTags.LAPIS_ORES) || state.is(BlockTags.REDSTONE_ORES)) return 55.0D;
        if (state.is(BlockTags.COAL_ORES)) return 45.0D;
        if (state.is(BlockTags.COPPER_ORES)) return 4.0D;
        return 0.0D;
    }
}
