package com.borya.ai.planner;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

public record ActionStep(
        ActionType type,
        @Nullable BlockPos targetPos,
        String detail
) {
    public enum ActionType {
        MOVE_TO,
        FLEE_FROM_DANGER,
        ATTACK_NEAREST_HOSTILE,
        EAT_INVENTORY_FOOD,
        GIVE_FOOD_TO_OWNER,
        HUNT_FOOD_ANIMAL,
        REST_OR_SLEEP,
        FOLLOW_OWNER,
        WAIT_IN_PLACE,
        PICKUP_ITEM_DROP,
        STORE_IN_CHEST,
        PEEK_IN_CHEST,
        HARVEST_CROP,
        FEED_ANIMAL,
        CHOP_LOG_BLOCK,
        MINE_ORE_BLOCK,
        CRAFT_USEFUL_ITEM,
        WANDER_EXPLORE
    }
}
