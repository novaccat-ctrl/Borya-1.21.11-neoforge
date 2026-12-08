package com.borya.dialogue;

import com.borya.ai.decision.BoryaState;
import com.borya.relationships.RelationshipTier;

public record DialogueContext(
        Situation situation,
        BoryaState state,
        boolean isNight,
        boolean isRaining,
        String biomeName,
        RelationshipTier tier,
        String detail
) {
    public enum Situation {
        FIRST_MEETING,
        RETURNING_HOME,
        JOURNEY_START,
        DANGER_SPOTTED,
        GIFT_RECEIVED,
        TASK_FAILED,
        MINING_TOGETHER,
        RESTING,
        NIGHT_FALL,
        FARMING_DONE,
        CRAFTING_DONE,
        HUNGRY_COMPLAINT,
        WALLED_IN_WARNING,
        WALLED_IN_LEAVE,
        EXHAUSTED,
        WOKE_UP,
        WILDLIFE_SPOTTED,
        BEE_PANIC,
        OCELOT_SPOTTED,
        WATER_COMPLAINT,
        RAIN_COMPLAINT,
        PLAYER_STARING,
        PLAYER_EATING,
        HOUSE_PROGRESS,
        CHOPPING_WOOD,
        CHEST_TOOK_FOOD,
        TNT_PANIC,
        CURIOUS_INSPECT,
        INSPECT_CHEST,
        BORED_CHAT,
        OPEN_DOOR_FUN,
        BED_BROKEN,
        SPECIAL_GIFT,
        TOTEM_SAVED,
        LIGHTNING_FRIGHT,
        PORTAL_GOODBYE,
        PORTAL_WELCOME_BACK,
        OWNER_DROPPED_ITEM,
        LONG_ABSENCE_GREETING,
        BURROW_HIDE,
        SHARED_FOOD_WITH_OWNER,
        HUNTED_FOR_FOOD,
        PET_MEET_FRIEND,
        PET_PLAY_TAG,
        PET_PLAY_HIDE,
        PET_PLAY_DANCE
    }
}
