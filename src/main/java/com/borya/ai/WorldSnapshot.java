package com.borya.ai;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

public record WorldSnapshot(
        long gameTime,
        boolean isNight,
        boolean isRaining,
        boolean isThundering,
        String biomeId,
        String dimensionId,
        BlockPos boryaPos,
        boolean ownerPresent,
        @Nullable BlockPos ownerPos,
        double distanceToOwner,
        boolean ownerLookingAtBorya,
        boolean ownerEatingNearby,
        boolean ownerCrouching,
        boolean ownerSleeping,
        boolean ownerHungry,
        double healthRatio,
        int hostileCount,
        boolean dangerExplosiveOrBeeNearby,
        boolean lightningNearby,
        boolean netherPortalNearby,
        boolean creeperOrSpiderNearby,
        @Nullable BlockPos nearestHostilePos,
        @Nullable BlockPos nearestBedPos,
        @Nullable BlockPos nearestChestPos,
        @Nullable BlockPos nearestCraftingTablePos,
        @Nullable BlockPos nearestMatureCropPos,
        @Nullable BlockPos nearestOrePos,
        @Nullable BlockPos nearestLogPos,
        @Nullable BlockPos nearestFlowerPos,
        @Nullable BlockPos nearestItemDropPos,
        @Nullable BlockPos nearestBreedableAnimalPos,
        @Nullable BlockPos nearestFoodAnimalPos,
        @Nullable String nearbyWildlifeKind,
        boolean nearHome,
        int houseCozyScore,
        boolean hasFoodInInventory,
        boolean hasPickaxe,
        boolean hasAxe,
        boolean hasWeapon,
        boolean hasSeeds,
        boolean hasAnimalFeed,
        boolean inventoryAlmostFull,
        double currentRegionRisk
) {
    public static WorldSnapshot empty(BlockPos pos) {
        return new WorldSnapshot(
                0L, false, false, false, "minecraft:plains", "minecraft:overworld",
                pos, false, null, Double.MAX_VALUE, false, false, false, false, false, 1.0D,
                0, false, false, false, false, null, null, null, null, null, null, null, null, null, null, null, null,
                false, 0, false, false, false, false, false, false, false, 0.0D
        );
    }

    public WorldSnapshot withHostiles(int count, @Nullable BlockPos hostilePos, double hpRatio) {
        return new WorldSnapshot(
                this.gameTime, this.isNight, this.isRaining, this.isThundering,
                this.biomeId, this.dimensionId, this.boryaPos,
                this.ownerPresent, this.ownerPos, this.distanceToOwner,
                this.ownerLookingAtBorya, this.ownerEatingNearby, this.ownerCrouching,
                this.ownerSleeping, this.ownerHungry, hpRatio,
                count, this.dangerExplosiveOrBeeNearby, this.lightningNearby,
                this.netherPortalNearby, this.creeperOrSpiderNearby, hostilePos,
                this.nearestBedPos, this.nearestChestPos, this.nearestCraftingTablePos,
                this.nearestMatureCropPos, this.nearestOrePos, this.nearestLogPos, this.nearestFlowerPos,
                this.nearestItemDropPos, this.nearestBreedableAnimalPos, this.nearestFoodAnimalPos, this.nearbyWildlifeKind,
                this.nearHome, this.houseCozyScore, this.hasFoodInInventory,
                this.hasPickaxe, this.hasAxe, this.hasWeapon, this.hasSeeds,
                this.hasAnimalFeed, this.inventoryAlmostFull, this.currentRegionRisk
        );
    }

    public WorldSnapshot withOre(@Nullable BlockPos orePos, boolean hasPick) {
        return new WorldSnapshot(
                this.gameTime, this.isNight, this.isRaining, this.isThundering,
                this.biomeId, this.dimensionId, this.boryaPos,
                this.ownerPresent, this.ownerPos, this.distanceToOwner,
                this.ownerLookingAtBorya, this.ownerEatingNearby, this.ownerCrouching,
                this.ownerSleeping, this.ownerHungry, this.healthRatio,
                this.hostileCount, this.dangerExplosiveOrBeeNearby, this.lightningNearby,
                this.netherPortalNearby, this.creeperOrSpiderNearby, this.nearestHostilePos,
                this.nearestBedPos, this.nearestChestPos, this.nearestCraftingTablePos,
                this.nearestMatureCropPos, orePos, this.nearestLogPos, this.nearestFlowerPos,
                this.nearestItemDropPos, this.nearestBreedableAnimalPos, this.nearestFoodAnimalPos, this.nearbyWildlifeKind,
                this.nearHome, this.houseCozyScore, this.hasFoodInInventory,
                hasPick, this.hasAxe, this.hasWeapon, this.hasSeeds,
                this.hasAnimalFeed, this.inventoryAlmostFull, this.currentRegionRisk
        );
    }
}
