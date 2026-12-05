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
        WOKE_UP
    }
}
