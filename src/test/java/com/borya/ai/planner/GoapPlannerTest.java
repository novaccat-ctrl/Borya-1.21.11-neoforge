package com.borya.ai.planner;

import com.borya.ai.WorldSnapshot;
import com.borya.ai.decision.GoalType;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class GoapPlannerTest {
    @Test
    void returnsNullForImpossibleGoals() {
        WorldSnapshot empty = WorldSnapshot.empty(BlockPos.ZERO);
        assertNull(GoapPlanner.buildPlan(GoalType.MINE_ORE, empty, null));
        assertNull(GoapPlanner.buildPlan(GoalType.EAT_FOOD, empty, null));
        assertNull(GoapPlanner.buildPlan(GoalType.RETURN_HOME_AND_REST, empty, null));
    }

    @Test
    void buildsMultiStepPlanForMiningWhenPreconditionsMet() {
        WorldSnapshot snap = WorldSnapshot.empty(BlockPos.ZERO)
                .withOre(new BlockPos(5, 64, 5), true);
        ActionPlan plan = GoapPlanner.buildPlan(GoalType.MINE_ORE, snap, null);
        assertNotNull(plan);
        assertEquals(2, plan.size());
        assertNotNull(plan.currentStep());
        assertEquals(ActionStep.ActionType.MOVE_TO, plan.currentStep().type());
        plan.advanceStep();
        assertNotNull(plan.currentStep());
        assertEquals(ActionStep.ActionType.MINE_ORE_BLOCK, plan.currentStep().type());
    }
}
