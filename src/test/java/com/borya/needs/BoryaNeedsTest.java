package com.borya.needs;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoryaNeedsTest {
    @Test
    void needsDecayAndRecoverAccordingToRules() {
        BoryaNeeds needs = new BoryaNeeds();
        double startHunger = needs.get(NeedType.HUNGER);
        double startFatigue = needs.get(NeedType.FATIGUE);

        for (int i = 0; i < 20; i++) {
            needs.updateSecond(true, true, false, false, false, false, 1.0D);
        }
        assertTrue(needs.get(NeedType.HUNGER) < startHunger);
        assertTrue(needs.get(NeedType.FATIGUE) > startFatigue);

        double fatigueBeforeRest = needs.get(NeedType.FATIGUE);
        for (int i = 0; i < 10; i++) {
            needs.updateSecond(false, true, true, true, false, true, 1.0D);
        }
        assertTrue(needs.get(NeedType.FATIGUE) < fatigueBeforeRest);
        needs.onAteFood(8);
        assertTrue(needs.get(NeedType.HUNGER) > startHunger - 5.0D);
    }
}
