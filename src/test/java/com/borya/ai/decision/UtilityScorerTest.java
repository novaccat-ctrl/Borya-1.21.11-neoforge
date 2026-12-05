package com.borya.ai.decision;

import com.borya.ai.WorldSnapshot;
import com.borya.memory.BoryaLearning;
import com.borya.needs.BoryaNeeds;
import com.borya.needs.NeedType;
import com.borya.relationships.BoryaRelationships;
import com.borya.skills.BoryaSkills;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UtilityScorerTest {
    @Test
    void criticalDangerOverridesHoldTime() {
        WorldSnapshot hostileSnap = new WorldSnapshot(
                100L, true, false, "minecraft:plains", "minecraft:overworld",
                BlockPos.ZERO, true, new BlockPos(2, 64, 0), 2.0D, 0.7D,
                2, new BlockPos(4, 64, 0), null, null, null, null, null, null, null,
                false, false, false, false, false, false, false, 0.2D
        );

        var sel = UtilityScorer.selectGoal(
                GoalType.EXPLORE_AREA, 10L, 100,
                false, true, null, false,
                hostileSnap, new BoryaNeeds(), new BoryaSkills(),
                new BoryaRelationships(), new BoryaLearning(),
                false, true, true, true
        );
        assertEquals(GoalType.FLEE_DANGER, sel.goal());
        assertTrue(sel.switched());
    }

    @Test
    void nonCriticalGoalDoesNotOscillateDuringHoldWindow() {
        WorldSnapshot calmSnap = WorldSnapshot.empty(BlockPos.ZERO);
        BoryaNeeds needs = new BoryaNeeds();
        needs.set(NeedType.EXPLORATION, 80.0D);

        var sel = UtilityScorer.selectGoal(
                GoalType.IDLE_OBSERVE, 25L, 100,
                false, false, null, false,
                calmSnap, needs, new BoryaSkills(),
                new BoryaRelationships(), new BoryaLearning(),
                false, true, true, true
        );
        assertEquals(GoalType.IDLE_OBSERVE, sel.goal());
        assertFalse(sel.switched());
    }
}
