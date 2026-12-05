package com.borya.ai;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

public record WorldSnapshot(
        long gameTime,
        boolean isNight,
        boolean isRaining,
        String biomeId,
        String dimensionId,
        BlockPos boryaPos,
        boolean ownerPresent,
        @Nullable BlockPos ownerPos,
        double distanceToOwner,
        double healthRatio,
        int hostileCount,
        @Nullable BlockPos nearestHostilePos,
        @Nullable BlockPos nearestBedPos,
        @Nullable BlockPos nearestChestPos,
        @Nullable BlockPos nearestCraftingTablePos,
        @Nullable BlockPos nearestMatureCropPos,
        @Nullable BlockPos nearestOrePos,
        @Nullable BlockPos nearestItemDropPos,
        @Nullable BlockPos nearestBreedableAnimalPos,
        boolean nearHome,
        boolean hasFoodInInventory,
        boolean hasPickaxe,
        boolean hasWeapon,
        boolean hasSeeds,
        boolean hasAnimalFeed,
        boolean inventoryAlmostFull,
        double currentRegionRisk
) {
    public static WorldSnapshot empty(BlockPos pos) {
        return new WorldSnapshot(
                0L, false, false, "minecraft:plains", "minecraft:overworld",
                pos, false, null, Double.MAX_VALUE, 1.0D,
                0, null, null, null, null, null, null, null, null,
                false, false, false, false, false, false, false, 0.0D
        );
    }
}
