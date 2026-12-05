package com.borya.ai.goals;

import com.borya.ai.decision.BoryaState;
import com.borya.entity.BoryaEntity;
import net.minecraft.world.entity.ai.goal.PanicGoal;

public class BoryaDangerReactionGoal extends PanicGoal {

    private final BoryaEntity borya;

    public BoryaDangerReactionGoal(BoryaEntity borya, double speedModifier) {
        super(borya, speedModifier);
        this.borya = borya;
    }

    @Override
    protected boolean shouldPanic() {
        return this.borya.getBoryaBrain().getCurrentState() == BoryaState.FLEEING || this.borya.isOnFire();
    }
}
