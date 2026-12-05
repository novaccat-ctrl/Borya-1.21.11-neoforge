package com.borya.navigation;

import com.borya.memory.BoryaLearning;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.phys.Vec3;

public final class BoryaNavigation {

    public enum MoveStatus {
        IN_PROGRESS,
        ARRIVED,
        RETRYING_DETOUR,
        STUCK_ABORTED
    }

    private final PathfinderMob mob;
    private BlockPos activeTarget;
    private Vec3 lastProgressPos;
    private int ticksWithoutProgress;
    private int retryCount;
    private int repathCooldown;

    public BoryaNavigation(PathfinderMob mob) {
        this.mob = mob;
    }

    public void reset() {
        this.activeTarget = null;
        this.lastProgressPos = null;
        this.ticksWithoutProgress = 0;
        this.retryCount = 0;
        this.repathCooldown = 0;
        this.mob.getNavigation().stop();
    }

    public MoveStatus moveTo(BlockPos target, double speed, double acceptDistSq, int maxRetries, BoryaLearning learning) {
        if (target == null) {
            return MoveStatus.STUCK_ABORTED;
        }
        if (this.mob.blockPosition().distSqr(target) <= acceptDistSq) {
            reset();
            return MoveStatus.ARRIVED;
        }

        // Промежуточная путевая точка для дальних походов домой (> 28 блоков)
        BlockPos navGoal = target;
        double distSq = this.mob.blockPosition().distSqr(target);
        if (distSq > 784.0D) {
            double dist = Math.sqrt(distSq);
            double step = 20.0D / dist;
            int wx = (int) Math.round(this.mob.getX() + (target.getX() - this.mob.getX()) * step);
            int wz = (int) Math.round(this.mob.getZ() + (target.getZ() - this.mob.getZ()) * step);
            navGoal = new BlockPos(wx, this.mob.getBlockY(), wz);
        }

        if (!target.equals(this.activeTarget)) {
            this.activeTarget = target;
            this.lastProgressPos = this.mob.position();
            this.ticksWithoutProgress = 0;
            this.retryCount = 0;
            this.repathCooldown = 0;
        }

        double effectiveSpeed = speed;
        if (learning != null && learning.getRegionRisk(navGoal) > 0.6D) {
            effectiveSpeed = Math.max(0.85D, speed * 0.9D);
        }

        if (this.repathCooldown <= 0) {
            this.mob.getNavigation().moveTo(navGoal.getX() + 0.5D, navGoal.getY(), navGoal.getZ() + 0.5D, effectiveSpeed);
            this.repathCooldown = 10;
        } else {
            this.repathCooldown--;
        }

        Vec3 currentPos = this.mob.position();
        if (this.lastProgressPos == null || currentPos.distanceToSqr(this.lastProgressPos) > 0.16D) {
            this.lastProgressPos = currentPos;
            this.ticksWithoutProgress = 0;
            return MoveStatus.IN_PROGRESS;
        }

        this.ticksWithoutProgress++;
        if (this.ticksWithoutProgress >= 40) {
            this.ticksWithoutProgress = 0;
            this.retryCount++;
            if (this.retryCount > maxRetries) {
                reset();
                return MoveStatus.STUCK_ABORTED;
            }

            BlockPos detour = computeDetour(navGoal, this.retryCount);
            this.mob.getJumpControl().jump();
            this.mob.getNavigation().moveTo(detour.getX() + 0.5D, detour.getY(), detour.getZ() + 0.5D, effectiveSpeed);
            this.repathCooldown = 12;
            return MoveStatus.RETRYING_DETOUR;
        }

        return MoveStatus.IN_PROGRESS;
    }

    private BlockPos computeDetour(BlockPos target, int attempt) {
        int sign = (attempt % 2 == 0) ? 1 : -1;
        int dx = Integer.compare(target.getX(), this.mob.getBlockX());
        int dz = Integer.compare(target.getZ(), this.mob.getBlockZ());
        return this.mob.blockPosition().offset(-dz * sign * 2 + dx, 0, dx * sign * 2 + dz);
    }

    public boolean isCompletelyBoxedIn() {
        BlockPos pos = this.mob.blockPosition();
        var level = this.mob.level();
        int blockedSides = 0;
        BlockPos[] sides = {pos.north(), pos.south(), pos.east(), pos.west()};
        for (BlockPos side : sides) {
            if (level.getBlockState(side).blocksMotion() && level.getBlockState(side.above()).blocksMotion()) {
                blockedSides++;
            }
        }
        boolean roofBlocked = level.getBlockState(pos.above(2)).blocksMotion();
        return blockedSides == 4 && roofBlocked;
    }
}
