package com.borya.entity;

public final class BoryaFollowLogic {

    public enum Action {
        IDLE_OR_WAIT,
        STOP,
        WALK_TO_OWNER,
        RUN_TO_OWNER,
        TELEPORT_TO_OWNER
    }

    public record Decision(Action action, double speedModifier) {
        public static final Decision IDLE = new Decision(Action.IDLE_OR_WAIT, 0.0D);
        public static final Decision STOP = new Decision(Action.STOP, 0.0D);
        public static final Decision TELEPORT = new Decision(Action.TELEPORT_TO_OWNER, 0.0D);
    }

    public record Parameters(
            double startFollowDistance,
            double stopFollowDistance,
            double sprintFollowDistance,
            double teleportDistance,
            double walkSpeedModifier,
            double runSpeedModifier
    ) {
        public Parameters {
            if (stopFollowDistance <= 0.0D) {
                throw new IllegalArgumentException("stopFollowDistance must be positive");
            }
            if (startFollowDistance < stopFollowDistance) {
                throw new IllegalArgumentException("startFollowDistance must be >= stopFollowDistance");
            }
            if (sprintFollowDistance < startFollowDistance) {
                throw new IllegalArgumentException("sprintFollowDistance must be >= startFollowDistance");
            }
            if (teleportDistance < sprintFollowDistance) {
                throw new IllegalArgumentException("teleportDistance must be >= sprintFollowDistance");
            }
        }
    }

    private BoryaFollowLogic() {
    }

    public static Decision evaluate(
            boolean followingEnabled,
            boolean currentlyMovingToOwner,
            boolean ownerValid,
            double distanceBlocks,
            Parameters params
    ) {
        if (!followingEnabled || !ownerValid || Double.isNaN(distanceBlocks) || distanceBlocks < 0.0D) {
            return Decision.IDLE;
        }
        if (distanceBlocks >= params.teleportDistance()) {
            return Decision.TELEPORT;
        }
        if (distanceBlocks >= params.sprintFollowDistance()) {
            return new Decision(Action.RUN_TO_OWNER, params.runSpeedModifier());
        }
        if (distanceBlocks >= params.startFollowDistance()) {
            return new Decision(Action.WALK_TO_OWNER, params.walkSpeedModifier());
        }
        if (distanceBlocks <= params.stopFollowDistance()) {
            return Decision.STOP;
        }
        if (currentlyMovingToOwner) {
            return new Decision(Action.WALK_TO_OWNER, params.walkSpeedModifier());
        }
        return Decision.IDLE;
    }
}
