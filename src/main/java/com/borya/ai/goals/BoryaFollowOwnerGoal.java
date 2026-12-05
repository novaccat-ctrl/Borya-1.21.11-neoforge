package com.borya.ai.goals;

import com.borya.ai.decision.BoryaState;
import com.borya.config.BoryaConfig;
import com.borya.entity.BoryaEntity;
import com.borya.entity.BoryaFollowLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

public class BoryaFollowOwnerGoal extends Goal {

    private final BoryaEntity borya;
    @Nullable
    private Player owner;
    private int recalcTicks;
    private boolean movingToOwner;

    public BoryaFollowOwnerGoal(BoryaEntity borya) {
        this.borya = borya;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!this.borya.isFollowing() || this.borya.isWaiting() || this.borya.isUnconscious()
                || this.borya.getBoryaBrain().getCurrentState() == BoryaState.FLEEING) {
            return false;
        }
        Player candidate = this.resolveTargetPlayer();
        if (candidate == null || candidate.isSpectator()) {
            return false;
        }
        double distance = this.borya.distanceTo(candidate);
        BoryaFollowLogic.Decision decision = BoryaFollowLogic.evaluate(true, false, true, distance, readParams());
        if (decision.action() == BoryaFollowLogic.Action.IDLE_OR_WAIT || decision.action() == BoryaFollowLogic.Action.STOP) {
            return false;
        }
        this.owner = candidate;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (!this.borya.isFollowing() || this.borya.isWaiting() || this.borya.isUnconscious() || this.owner == null) {
            return false;
        }
        if (!this.owner.isAlive() || this.owner.isSpectator() || this.owner.level() != this.borya.level()) {
            return false;
        }
        double distance = this.borya.distanceTo(this.owner);
        BoryaFollowLogic.Decision decision = BoryaFollowLogic.evaluate(true, this.movingToOwner, true, distance, readParams());
        return decision.action() != BoryaFollowLogic.Action.STOP && decision.action() != BoryaFollowLogic.Action.IDLE_OR_WAIT;
    }

    @Override
    public void start() {
        this.recalcTicks = 0;
        this.movingToOwner = true;
    }

    @Override
    public void stop() {
        this.owner = null;
        this.movingToOwner = false;
        this.borya.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.owner == null) {
            return;
        }
        this.borya.getLookControl().setLookAt(this.owner, 10.0F, (float) this.borya.getMaxHeadXRot());
        if (--this.recalcTicks > 0) {
            return;
        }
        this.recalcTicks = BoryaConfig.FOLLOW_RECALC_TICKS.get();
        double distance = this.borya.distanceTo(this.owner);
        BoryaFollowLogic.Decision decision = BoryaFollowLogic.evaluate(
                this.borya.isFollowing(), this.movingToOwner, this.owner.isAlive(), distance, readParams());
        switch (decision.action()) {
            case TELEPORT_TO_OWNER -> {
                if (this.tryTeleportNearOwner(this.owner)) {
                    this.borya.getNavigation().stop();
                    this.movingToOwner = false;
                }
            }
            case WALK_TO_OWNER, RUN_TO_OWNER -> {
                this.movingToOwner = true;
                this.borya.getNavigation().moveTo(this.owner, decision.speedModifier());
            }
            case STOP, IDLE_OR_WAIT -> {
                this.movingToOwner = false;
                this.borya.getNavigation().stop();
            }
        }
    }

    @Nullable
    private Player resolveTargetPlayer() {
        Player bound = this.borya.getOwner();
        if (bound != null && bound.level() == this.borya.level()) {
            return bound;
        }
        return null;
    }

    private boolean tryTeleportNearOwner(Player target) {
        BlockPos origin = target.blockPosition();
        Level level = this.borya.level();
        for (int attempt = 0; attempt < 12; attempt++) {
            int dx = this.borya.getRandom().nextInt(7) - 3;
            int dz = this.borya.getRandom().nextInt(7) - 3;
            if (Math.abs(dx) <= 1 && Math.abs(dz) <= 1) {
                continue;
            }
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos candidate = origin.offset(dx, dy, dz);
                if (isSafeTeleportPos(level, candidate)) {
                    this.borya.snapTo(candidate.getX() + 0.5D, candidate.getY(), candidate.getZ() + 0.5D,
                            this.borya.getYRot(), this.borya.getXRot());
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isSafeTeleportPos(Level level, BlockPos pos) {
        BlockState feet = level.getBlockState(pos);
        BlockState head = level.getBlockState(pos.above());
        BlockState below = level.getBlockState(pos.below());
        return feet.isAir() && head.isAir() && below.blocksMotion();
    }

    private static BoryaFollowLogic.Parameters readParams() {
        double stop = BoryaConfig.STOP_FOLLOW_DISTANCE.get();
        double start = Math.max(stop, BoryaConfig.START_FOLLOW_DISTANCE.get());
        double sprint = Math.max(start, BoryaConfig.SPRINT_FOLLOW_DISTANCE.get());
        double teleport = Math.max(sprint, BoryaConfig.TELEPORT_DISTANCE.get());
        return new BoryaFollowLogic.Parameters(start, stop, sprint, teleport, 1.0D, 1.25D);
    }
}
