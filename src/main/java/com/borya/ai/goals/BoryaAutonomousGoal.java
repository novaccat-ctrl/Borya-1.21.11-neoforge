package com.borya.ai.goals;

import com.borya.entity.BoryaEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

public final class BoryaAutonomousGoal extends Goal {

    private final BoryaEntity borya;

    public BoryaAutonomousGoal(BoryaEntity borya) {
        this.borya = borya;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return !this.borya.level().isClientSide();
    }

    @Override
    public boolean canContinueToUse() {
        return !this.borya.level().isClientSide() && this.borya.isAlive();
    }

    @Override
    public void tick() {
        if (this.borya.level() instanceof ServerLevel serverLevel) {
            this.borya.getBoryaBrain().serverTick(serverLevel);
        }
    }
}
