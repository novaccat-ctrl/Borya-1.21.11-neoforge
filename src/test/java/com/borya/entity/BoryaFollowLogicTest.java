package com.borya.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BoryaFollowLogicTest {

    private static final BoryaFollowLogic.Parameters PARAMS =
            new BoryaFollowLogic.Parameters(5.0D, 2.5D, 11.0D, 26.0D, 1.0D, 1.25D);

    @Test
    void waitModeAlwaysReturnsIdle() {
        BoryaFollowLogic.Decision decision = BoryaFollowLogic.evaluate(
                false, true, true, 40.0D, PARAMS);
        assertEquals(BoryaFollowLogic.Action.IDLE_OR_WAIT, decision.action());
    }

    @Test
    void closeDistanceStopsMovement() {
        BoryaFollowLogic.Decision decision = BoryaFollowLogic.evaluate(
                true, true, true, 2.0D, PARAMS);
        assertEquals(BoryaFollowLogic.Action.STOP, decision.action());
    }

    @Test
    void hysteresisPreventsOscillationBetweenStopAndStart() {
        BoryaFollowLogic.Decision whenIdle = BoryaFollowLogic.evaluate(
                true, false, true, 3.5D, PARAMS);
        assertEquals(BoryaFollowLogic.Action.IDLE_OR_WAIT, whenIdle.action());

        BoryaFollowLogic.Decision whenMoving = BoryaFollowLogic.evaluate(
                true, true, true, 3.5D, PARAMS);
        assertEquals(BoryaFollowLogic.Action.WALK_TO_OWNER, whenMoving.action());
    }

    @Test
    void mediumDistanceWalksAndLargeDistanceRuns() {
        BoryaFollowLogic.Decision walk = BoryaFollowLogic.evaluate(
                true, false, true, 6.0D, PARAMS);
        assertEquals(BoryaFollowLogic.Action.WALK_TO_OWNER, walk.action());
        assertEquals(1.0D, walk.speedModifier());

        BoryaFollowLogic.Decision run = BoryaFollowLogic.evaluate(
                true, false, true, 14.0D, PARAMS);
        assertEquals(BoryaFollowLogic.Action.RUN_TO_OWNER, run.action());
        assertEquals(1.25D, run.speedModifier());
    }

    @Test
    void extremeDistanceTriggersTeleport() {
        BoryaFollowLogic.Decision teleport = BoryaFollowLogic.evaluate(
                true, true, true, 30.0D, PARAMS);
        assertEquals(BoryaFollowLogic.Action.TELEPORT_TO_OWNER, teleport.action());
    }

    @Test
    void invalidParametersThrow() {
        assertThrows(IllegalArgumentException.class, () ->
                new BoryaFollowLogic.Parameters(2.0D, 3.0D, 10.0D, 20.0D, 1.0D, 1.25D));
    }
}
