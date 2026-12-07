package com.borya.ai;

import com.borya.BoryaMod;
import com.borya.ai.decision.BoryaState;
import com.borya.ai.decision.GoalType;
import com.borya.ai.decision.UtilityScorer;
import com.borya.ai.planner.ActionPlan;
import com.borya.ai.planner.ActionStep;
import com.borya.ai.planner.GoapPlanner;
import com.borya.config.BoryaConfig;
import com.borya.data.BoryaDiagnostics;
import com.borya.dialogue.DialogueContext;
import com.borya.entity.BoryaEntity;
import com.borya.inventory.BoryaInventory;
import com.borya.memory.KnownLocation;
import com.borya.navigation.BoryaNavigation;
import com.borya.needs.NeedType;
import com.borya.skills.SkillBranch;
import com.borya.skills.SkillNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class BoryaBrain {

    private enum BreakResult {
        IN_PROGRESS,
        BROKEN,
        WRONG_TOOL,
        IMPOSSIBLE
    }

    private final BoryaEntity borya;
    private final PerceptionSystem perception = new PerceptionSystem();
    private final BoryaNavigation navigation;
    private final BoryaDiagnostics diagnostics = new BoryaDiagnostics();

    private BoryaState currentState = BoryaState.IDLE;
    private GoalType currentGoal = GoalType.IDLE_OBSERVE;
    private @Nullable GoalType playerRequestedGoal;
    private @Nullable ActionPlan activePlan;

    private long ticksOnCurrentGoal;
    private long lastSpokeGameTime = -200L;
    private int decisionCooldown;
    private int boxedCheckCooldown;
    private int ambientReactionCooldown;
    private int staringTicks;
    private int lastHouseScore;
    private int curiousTicks;
    private int curiousCooldown;
    private int chestPeekTicks;
    private int happyJumpTicks;
    private int burrowTicks;
    private int burrowCooldown;
    private int lightningCooldown;
    private int portalNotifyCooldown;
    private int idleStillTicks;
    private int shareFoodCooldown;
    private int logsChoppedInPlan;
    private float breakProgress;
    private int breakSoundTick;
    private @Nullable BlockPos breakTargetPos;
    private @Nullable BlockPos burrowCapPos;
    private @Nullable BlockPos openedChestPos;
    private @Nullable BlockPos lastOpenedDoorPos;
    private @Nullable BlockPos exploreTarget;
    private @Nullable Vec3 curiousTarget;
    private boolean lastKnownNight;
    private boolean lastKnownRain;

    public BoryaBrain(BoryaEntity borya) {
        this.borya = borya;
        this.navigation = new BoryaNavigation(borya);
    }

    public void serverTick(ServerLevel level) {
        if (this.borya.isUnconscious()) {
            this.currentState = BoryaState.UNCONSCIOUS;
            this.borya.setSleepingOnBed(false);
            this.borya.setCuriousCrouching(false);
            this.borya.setMoodCode(2);
            closeOpenedChest(level);
            resetBreaking(level);
            this.navigation.reset();
            return;
        }

        long t0 = System.nanoTime();
        WorldSnapshot snap = this.perception.getOrRefresh(this.borya, level, false);
        this.diagnostics.recordPerceptionTimeNs(System.nanoTime() - t0);

        if (this.shareFoodCooldown > 0) this.shareFoodCooldown--;

        if (this.borya.tickCount % 5 == 0) {
            updateEyeTracking(snap);
        }

        if (this.happyJumpTicks > 0) {
            this.happyJumpTicks--;
            this.borya.setMoodCode(1);
            this.borya.setHappyJumping(true);
            if (this.borya.onGround() && this.happyJumpTicks % 10 == 0) {
                this.borya.getJumpControl().jump();
            }
            if (this.happyJumpTicks == 0) {
                this.borya.setHappyJumping(false);
            }
        }

        if (handlePanicBurrow(level, snap)) {
            return;
        }

        if (this.borya.tickCount % 8 == 0 && !this.borya.isSleepingOnBed()) {
            tryOpenDoorsAhead(level);
        }

        if (this.borya.tickCount % 20 == 0) {
            boolean activeWork = this.currentState == BoryaState.MINING
                    || this.currentState == BoryaState.WOODCUTTING
                    || this.currentState == BoryaState.FARMING
                    || this.currentState == BoryaState.COMBAT
                    || this.currentState == BoryaState.HUNTING
                    || this.currentState == BoryaState.EXPLORING;
            boolean resting = this.currentState == BoryaState.RESTING || this.currentState == BoryaState.SLEEPING;

            this.borya.getNeeds().updateSecond(
                    activeWork,
                    snap.isNight(),
                    resting,
                    snap.ownerPresent() && snap.distanceToOwner() <= 10.0D,
                    snap.hostileCount() > 0 || snap.dangerExplosiveOrBeeNearby(),
                    snap.nearHome(),
                    snap.healthRatio()
            );

            handleAmbientLiveliness(level, snap);
            updateMoodAndSleepState(snap);

            if (this.borya.getNeeds().isExhausted()) {
                this.borya.enterUnconsciousState();
                return;
            }
        }

        if (this.borya.tickCount % 15 == 0) {
            pickupVeryCloseDrops(level);
        }

        if (--this.boxedCheckCooldown <= 0) {
            this.boxedCheckCooldown = 60;
            if (this.navigation.isCompletelyBoxedIn()) {
                boolean shouldLeave = this.borya.getRelationships().onWalledInDetected();
                this.borya.getMemory().addEpisode(level.getGameTime(), "relationship",
                        "Меня замуровали в замкнутом пространстве", this.borya.blockPosition(), 5);
                if (shouldLeave) {
                    this.borya.say(DialogueContext.Situation.WALLED_IN_LEAVE, "");
                    this.borya.setFollowing(false);
                    this.borya.setWaiting(true);
                    this.borya.setOwnerUuid(null);
                } else {
                    this.borya.say(DialogueContext.Situation.WALLED_IN_WARNING, "");
                }
            }
        }

        if (--this.decisionCooldown <= 0 || this.activePlan == null || this.activePlan.isComplete()) {
            this.decisionCooldown = BoryaConfig.DECISION_INTERVAL_TICKS.get();
            long d0 = System.nanoTime();
            evaluateAndPlan(level, snap);
            this.diagnostics.recordDecisionTimeNs(System.nanoTime() - d0);
        }

        this.ticksOnCurrentGoal++;
        updateSittingPose(snap);

        if (handleCuriousInspection(snap)) {
            return;
        }

        executeCurrentPlan(level, snap);
    }

    private BreakResult stepBreakBlock(ServerLevel level, BlockPos targetPos, BlockState state, boolean requireCorrectTool) {
        float hardness = state.getDestroySpeed(level, targetPos);
        if (hardness < 0.0F) {
            return BreakResult.IMPOSSIBLE;
        }
        ItemStack tool = this.borya.getMainHandItem();
        boolean correct = !state.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(state);
        if (requireCorrectTool && !correct) {
            return BreakResult.WRONG_TOOL;
        }

        if (!targetPos.equals(this.breakTargetPos)) {
            resetBreaking(level);
            this.breakTargetPos = targetPos;
            this.breakProgress = 0.0F;
            this.breakSoundTick = 0;
        }

        float speedFactor = tool.getDestroySpeed(state);
        float perTick = speedFactor / Math.max(0.2F, hardness) / (correct ? 30.0F : 100.0F);
        this.breakProgress += perTick;

        int stage = Math.min(9, (int) (this.breakProgress * 10.0F));
        level.destroyBlockProgress(this.borya.getId(), targetPos, stage);

        if (this.breakSoundTick++ % 5 == 0) {
            this.borya.swing(InteractionHand.MAIN_HAND);
            level.playSound(null, targetPos, state.getSoundType().getHitSound(),
                    this.borya.getSoundSource(), 0.6F, 1.0F);
        }

        if (this.breakProgress >= 1.0F) {
            resetBreaking(level);
            if (!tool.isEmpty()) {
                tool.hurtAndBreak(1, this.borya, EquipmentSlot.MAINHAND);
            }
            return BreakResult.BROKEN;
        }
        return BreakResult.IN_PROGRESS;
    }

    private void resetBreaking(ServerLevel level) {
        if (this.breakTargetPos != null) {
            level.destroyBlockProgress(this.borya.getId(), this.breakTargetPos, -1);
            this.breakTargetPos = null;
        }
        this.breakProgress = 0.0F;
        this.breakSoundTick = 0;
    }

    private void tryOpenDoorsAhead(ServerLevel level) {
        BlockPos pos = this.borya.blockPosition();
        Direction dir = this.borya.getDirection();
        BlockPos[] candidates = {pos, pos.relative(dir), pos.relative(dir).above(), pos.above()};
        for (BlockPos check : candidates) {
            BlockState state = level.getBlockState(check);
            if (state.getBlock() instanceof DoorBlock door && !state.getValue(DoorBlock.OPEN)) {
                door.setOpen(this.borya, level, state, check, true);
                this.lastOpenedDoorPos = check;
                return;
            }
            if (state.getBlock() instanceof FenceGateBlock && !state.getValue(FenceGateBlock.OPEN)) {
                level.setBlock(check, state.setValue(FenceGateBlock.OPEN, true), 10);
                level.playSound(null, check, SoundEvents.FENCE_GATE_OPEN, this.borya.getSoundSource(), 0.7F, 1.0F);
                this.lastOpenedDoorPos = check;
                return;
            }
        }
        if (this.lastOpenedDoorPos != null && this.borya.blockPosition().distSqr(this.lastOpenedDoorPos) > 9.0D) {
            BlockState old = level.getBlockState(this.lastOpenedDoorPos);
            if (old.getBlock() instanceof DoorBlock door && old.getValue(DoorBlock.OPEN)) {
                door.setOpen(this.borya, level, old, this.lastOpenedDoorPos, false);
            } else if (old.getBlock() instanceof FenceGateBlock && old.getValue(FenceGateBlock.OPEN)) {
                level.setBlock(this.lastOpenedDoorPos, old.setValue(FenceGateBlock.OPEN, false), 10);
            }
            this.lastOpenedDoorPos = null;
        }
    }

    private boolean handleCuriousInspection(WorldSnapshot snap) {
        if (this.curiousCooldown > 0) this.curiousCooldown--;

        boolean emergency = snap.dangerExplosiveOrBeeNearby() || snap.hostileCount() > 0
                || snap.ownerSleeping()
                || this.currentState == BoryaState.SLEEPING
                || this.currentState == BoryaState.RESTING
                || this.currentState == BoryaState.PEEKING_CHEST
                || this.currentState == BoryaState.MINING
                || this.currentState == BoryaState.WOODCUTTING;
        if (emergency) {
            stopCuriousInspection();
            return false;
        }

        if (this.curiousTicks > 0) {
            this.curiousTicks--;
            this.navigation.reset();
            this.borya.setCuriousCrouching(true);
            this.borya.setMoodCode(5);
            if (this.curiousTarget != null) {
                this.borya.getLookControl().setLookAt(this.curiousTarget.x, this.curiousTarget.y, this.curiousTarget.z,
                        25.0F, 30.0F);
            }
            if (this.curiousTicks == 0) {
                stopCuriousInspection();
            }
            return true;
        }

        boolean freeToInspect = this.currentState == BoryaState.IDLE
                || this.currentState == BoryaState.EXPLORING
                || (this.currentState == BoryaState.FOLLOWING && snap.distanceToOwner() <= 4.0D);
        if (!freeToInspect || this.curiousCooldown > 0) {
            return false;
        }

        Vec3 target = null;
        String detail = "";
        if (snap.ownerCrouching() && snap.ownerPos() != null && snap.distanceToOwner() <= 5.0D) {
            target = Vec3.atCenterOf(snap.ownerPos());
            detail = "crouch";
        } else if (snap.nearestFlowerPos() != null && snap.nearestFlowerPos().distSqr(snap.boryaPos()) <= 30.0D) {
            target = Vec3.atCenterOf(snap.nearestFlowerPos());
            detail = "flower";
        } else if (snap.nearestBreedableAnimalPos() != null && snap.nearestBreedableAnimalPos().distSqr(snap.boryaPos()) <= 36.0D) {
            target = Vec3.atCenterOf(snap.nearestBreedableAnimalPos());
            detail = "animal";
        } else if (snap.nearestCraftingTablePos() != null && snap.nearestCraftingTablePos().distSqr(snap.boryaPos()) <= 25.0D) {
            target = Vec3.atCenterOf(snap.nearestCraftingTablePos());
            detail = "workbench";
        }

        if (target != null && this.borya.getRandom().nextFloat() < 0.04F) {
            this.curiousTarget = target;
            this.curiousTicks = 55 + this.borya.getRandom().nextInt(30);
            this.curiousCooldown = 180;
            this.borya.setCuriousCrouching(true);
            this.borya.setHeadTilt((this.borya.getRandom().nextBoolean() ? 1.0F : -1.0F) * 0.25F);
            this.borya.setMoodCode(5);
            if (this.ambientReactionCooldown <= 0 && this.borya.level() instanceof ServerLevel sl) {
                this.ambientReactionCooldown = 200;
                sayTracked(sl, DialogueContext.Situation.CURIOUS_INSPECT, detail);
            }
            return true;
        }
        return false;
    }

    private void stopCuriousInspection() {
        this.curiousTicks = 0;
        this.curiousTarget = null;
        this.borya.setCuriousCrouching(false);
        this.borya.setHeadTilt(0.0F);
    }

    private void updateEyeTracking(WorldSnapshot snap) {
        Vec3 target = this.curiousTarget;
        if (target == null && this.openedChestPos != null) {
            target = Vec3.atCenterOf(this.openedChestPos);
        } else if (target == null && this.breakTargetPos != null) {
            target = Vec3.atCenterOf(this.breakTargetPos);
        } else if (target == null && snap.nearestHostilePos() != null) {
            target = Vec3.atCenterOf(snap.nearestHostilePos());
        } else if (target == null && snap.ownerPresent() && snap.distanceToOwner() <= 10.0D && snap.ownerPos() != null) {
            target = Vec3.atCenterOf(snap.ownerPos()).add(0.0D, 1.4D, 0.0D);
        } else if (target == null && snap.nearestFlowerPos() != null) {
            target = Vec3.atCenterOf(snap.nearestFlowerPos());
        }

        if (target == null) {
            float idleSweep = (float) Math.sin(this.borya.tickCount * 0.06D) * 0.60F;
            this.borya.setEyeLook(idleSweep, 0.0F);
            return;
        }

        double dx = target.x - this.borya.getX();
        double dy = target.y - this.borya.getEyeY();
        double dz = target.z - this.borya.getZ();
        double horizDist = Math.sqrt(dx * dx + dz * dz);
        if (horizDist > 0.05D) {
            float targetYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0D);
            float yawDiff = Mth.wrapDegrees(targetYaw - this.borya.getYHeadRot());
            float targetPitch = (float) (-Math.toDegrees(Math.atan2(dy, horizDist)));
            float pitchDiff = targetPitch - this.borya.getXRot();
            float eyeX = Mth.clamp(-yawDiff / 32.0F, -1.0F, 1.0F);
            float eyeY = Mth.clamp(pitchDiff / 32.0F, -1.0F, 1.0F);
            if (Math.abs(eyeX) < 0.12F && (this.borya.tickCount % 64) < 16) {
                eyeX = ((this.borya.tickCount / 64) % 2 == 0 ? 0.35F : -0.35F);
            }
            this.borya.setEyeLook(eyeX, eyeY);
        }
    }

    private void handleAmbientLiveliness(ServerLevel level, WorldSnapshot snap) {
        if (this.ambientReactionCooldown > 0) this.ambientReactionCooldown -= 20;
        if (this.lightningCooldown > 0) this.lightningCooldown -= 20;
        if (this.portalNotifyCooldown > 0) this.portalNotifyCooldown -= 20;

        if (snap.lightningNearby() && this.lightningCooldown <= 0) {
            this.lightningCooldown = 200;
            this.borya.setMoodCode(2);
            this.borya.getJumpControl().jump();
            sayTracked(level, DialogueContext.Situation.LIGHTNING_FRIGHT, "");
        } else if (snap.netherPortalNearby() && snap.ownerPresent() && snap.distanceToOwner() <= 8.0D
                && this.portalNotifyCooldown <= 0) {
            this.portalNotifyCooldown = 400;
            sayTracked(level, DialogueContext.Situation.PORTAL_GOODBYE, "");
        }

        if (snap.isNight() && !this.lastKnownNight) {
            sayTracked(level, DialogueContext.Situation.NIGHT_FALL, "");
            if (snap.ownerPresent() && snap.nearHome()) {
                this.borya.getLearning().observePlayerAtHomeAtNight(true);
            }
        }
        this.lastKnownNight = snap.isNight();

        if (snap.isRaining() && !this.lastKnownRain) {
            sayTracked(level, DialogueContext.Situation.RAIN_COMPLAINT, "");
        }
        this.lastKnownRain = snap.isRaining();

        if (snap.ownerLookingAtBorya()) {
            this.staringTicks += 20;
            if (this.staringTicks >= 60 && this.ambientReactionCooldown <= 0) {
                this.staringTicks = 0;
                this.ambientReactionCooldown = 240;
                sayTracked(level, DialogueContext.Situation.PLAYER_STARING, "");
            }
        } else {
            this.staringTicks = 0;
        }

        if (this.ambientReactionCooldown <= 0) {
            if (this.borya.isInWater()) {
                this.ambientReactionCooldown = 220;
                sayTracked(level, DialogueContext.Situation.WATER_COMPLAINT, "");
            } else if (snap.ownerEatingNearby() && this.borya.getNeeds().get(NeedType.HUNGER) < 65.0D) {
                this.ambientReactionCooldown = 200;
                sayTracked(level, DialogueContext.Situation.PLAYER_EATING, "");
            } else if ("bee".equals(snap.nearbyWildlifeKind())) {
                this.ambientReactionCooldown = 180;
                sayTracked(level, DialogueContext.Situation.BEE_PANIC, "");
            } else if ("ocelot".equals(snap.nearbyWildlifeKind())) {
                this.ambientReactionCooldown = 320;
                sayTracked(level, DialogueContext.Situation.OCELOT_SPOTTED, "");
            } else if (snap.nearbyWildlifeKind() != null && this.borya.getRandom().nextFloat() < 0.25F) {
                this.ambientReactionCooldown = 280;
                sayTracked(level, DialogueContext.Situation.WILDLIFE_SPOTTED, snap.nearbyWildlifeKind());
            } else if (snap.ownerPresent() && snap.distanceToOwner() <= 16.0D
                    && (level.getGameTime() - this.lastSpokeGameTime) >= 1100L
                    && !this.borya.isSleepingOnBed()
                    && this.borya.getRandom().nextFloat() < 0.35F) {
                this.ambientReactionCooldown = 500;
                boolean underground = !level.canSeeSky(this.borya.blockPosition()) && this.borya.getBlockY() < 58;
                sayTracked(level, DialogueContext.Situation.BORED_CHAT, underground ? "underground" : "surface");
            }
        }

        if (this.borya.getNeeds().get(NeedType.HUNGER) < 22.0D && !snap.hasFoodInInventory()
                && this.borya.tickCount % 320 == 0) {
            sayTracked(level, DialogueContext.Situation.HUNGRY_COMPLAINT, "");
        }
    }

    private void sayTracked(ServerLevel level, DialogueContext.Situation situation, String detail) {
        this.lastSpokeGameTime = level.getGameTime();
        this.borya.say(situation, detail);
    }

    private void updateMoodAndSleepState(WorldSnapshot snap) {
        boolean sleeping = this.currentState == BoryaState.SLEEPING || this.currentState == BoryaState.RESTING;
        this.borya.setSleepingOnBed(sleeping);

        if (this.curiousTicks > 0 || this.chestPeekTicks > 0) {
            this.borya.setMoodCode(5);
        } else if (snap.dangerExplosiveOrBeeNearby() || snap.hostileCount() > 0 || this.currentState == BoryaState.FLEEING) {
            this.borya.setMoodCode(2);
        } else if (this.borya.isInWater() || this.borya.getNeeds().get(NeedType.HUNGER) < 25.0D) {
            this.borya.setMoodCode(3);
        } else if (this.borya.getNeeds().get(NeedType.FATIGUE) > 70.0D || sleeping) {
            this.borya.setMoodCode(4);
        } else if (snap.nearHome() || this.borya.getNeeds().get(NeedType.SOCIAL) > 75.0D) {
            this.borya.setMoodCode(1);
        } else {
            this.borya.setMoodCode(0);
        }
    }

    public void onOwnerPlacedBuildingBlock(int cozyScore) {
        if (cozyScore >= this.lastHouseScore + 20 && cozyScore >= 40) {
            this.lastHouseScore = cozyScore;
            if (this.borya.level() instanceof ServerLevel sl) {
                sayTracked(sl, DialogueContext.Situation.HOUSE_PROGRESS, String.valueOf(Math.min(100, cozyScore)));
            }
        }
    }

    private void pickupVeryCloseDrops(ServerLevel level) {
        AABB box = this.borya.getBoundingBox().inflate(2.4D);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, box,
                e -> e.isAlive() && !e.getItem().isEmpty() && !e.hasPickUpDelay());
        boolean pickedFresh = false;
        for (ItemEntity drop : drops) {
            boolean freshDrop = drop.getAge() < 60;
            ItemStack copy = drop.getItem().copy();
            ItemStack rem = this.borya.getBoryaInventory().addItem(copy);
            if (rem.isEmpty()) {
                drop.discard();
                this.borya.equipBestGearFromInventory();
                if (freshDrop) pickedFresh = true;
            } else if (rem.getCount() < copy.getCount()) {
                drop.setItem(rem);
                if (freshDrop) pickedFresh = true;
            }
        }
        if (pickedFresh && this.ambientReactionCooldown <= 0) {
            this.ambientReactionCooldown = 180;
            sayTracked(level, DialogueContext.Situation.OWNER_DROPPED_ITEM, "");
        }
    }

    private void evaluateAndPlan(ServerLevel level, WorldSnapshot snap) {
        Optional<KnownLocation> homeLoc = this.borya.getMemory().getHome(snap.dimensionId());
        BlockPos homePos = homeLoc.map(KnownLocation::toBlockPos).orElse(null);

        UtilityScorer.Selection sel = UtilityScorer.selectGoal(
                this.currentGoal,
                this.ticksOnCurrentGoal,
                BoryaConfig.MIN_GOAL_HOLD_TICKS.get(),
                this.borya.isWaiting(),
                this.borya.isFollowing(),
                this.playerRequestedGoal,
                homePos != null,
                snap,
                this.borya.getNeeds(),
                this.borya.getSkills(),
                this.borya.getRelationships(),
                this.borya.getLearning(),
                canCraftAnything(),
                BoryaConfig.AUTONOMY_ENABLED.get(),
                BoryaConfig.AUTONOMOUS_FARMING_ENABLED.get(),
                BoryaConfig.AUTONOMOUS_MINING_ENABLED.get()
        );

        if (sel.switched() || this.activePlan == null || this.activePlan.isComplete()) {
            GoalType chosen = sel.goal();
            ActionPlan nextPlan = GoapPlanner.buildPlan(chosen, snap, homePos);
            if (nextPlan == null) {
                chosen = GoalType.IDLE_OBSERVE;
                nextPlan = GoapPlanner.buildPlan(chosen, snap, homePos);
            }
            if (sel.switched()) {
                this.ticksOnCurrentGoal = 0;
                this.navigation.reset();
                this.exploreTarget = null;
                this.chestPeekTicks = 0;
                this.logsChoppedInPlan = 0;
                resetBreaking(level);
                closeOpenedChest(level);
                this.borya.setSleepingOnBed(false);
                stopCuriousInspection();
                if (chosen == GoalType.RETURN_HOME_AND_REST) {
                    sayTracked(level, DialogueContext.Situation.RETURNING_HOME, "");
                } else if (chosen == GoalType.FLEE_DANGER && !snap.dangerExplosiveOrBeeNearby()) {
                    sayTracked(level, DialogueContext.Situation.DANGER_SPOTTED, "");
                }
            }
            this.currentGoal = chosen;
            this.currentState = chosen.getState();
            this.activePlan = nextPlan;
            this.borya.getMemory().setWorkingState(chosen.getRuTitle(),
                    nextPlan != null && nextPlan.currentStep() != null ? nextPlan.currentStep().detail() : "Осмотр");
        }
    }

    private void executeCurrentPlan(ServerLevel level, WorldSnapshot snap) {
        if (this.activePlan == null || this.activePlan.isComplete()) {
            return;
        }
        ActionStep step = this.activePlan.currentStep();
        if (step == null) {
            return;
        }

        this.borya.getMemory().setWorkingState(this.currentGoal.getRuTitle(), step.detail());

        switch (step.type()) {
            case MOVE_TO -> {
                double acceptSq = (this.currentGoal == GoalType.RETURN_HOME_AND_REST
                        || this.currentGoal == GoalType.SLEEP_OR_REST) ? 2.25D : 6.25D;
                BoryaNavigation.MoveStatus status = this.navigation.moveTo(
                        step.targetPos(),
                        this.currentGoal == GoalType.FLEE_DANGER ? 1.32D : 1.05D,
                        acceptSq,
                        BoryaConfig.MAX_PLAN_RETRIES.get(),
                        this.borya.getLearning()
                );
                if (status == BoryaNavigation.MoveStatus.ARRIVED) {
                    this.activePlan.advanceStep();
                } else if (status == BoryaNavigation.MoveStatus.STUCK_ABORTED) {
                    handleStepFailure("путь перекрыт");
                }
            }
            case FLEE_FROM_DANGER -> {
                BlockPos fleeTarget = computeSafeRetreatPos(snap);
                BoryaNavigation.MoveStatus status = this.navigation.moveTo(
                        fleeTarget, 1.32D, 4.0D, 2, this.borya.getLearning()
                );
                if (status == BoryaNavigation.MoveStatus.ARRIVED || (snap.hostileCount() == 0 && !snap.dangerExplosiveOrBeeNearby())) {
                    completePlan();
                } else if (status == BoryaNavigation.MoveStatus.STUCK_ABORTED) {
                    handleStepFailure("путь отхода перекрыт");
                }
            }
            case ATTACK_NEAREST_HOSTILE -> executeCombat(level);
            case EAT_INVENTORY_FOOD -> executeEat(level);
            case GIVE_FOOD_TO_OWNER -> executeGiveFoodToOwner(level);
            case HUNT_FOOD_ANIMAL -> executeHuntFood(level, step.targetPos());
            case REST_OR_SLEEP -> executeRest(level, snap, step.targetPos());
            case FOLLOW_OWNER -> executeFollow();
            case WAIT_IN_PLACE -> this.navigation.reset();
            case PICKUP_ITEM_DROP -> executePickup(level);
            case STORE_IN_CHEST -> executeStoreInChest(level, step.targetPos());
            case PEEK_IN_CHEST -> executePeekInChest(level, step.targetPos());
            case HARVEST_CROP -> executeHarvest(level, step.targetPos());
            case FEED_ANIMAL -> executeFeedAnimal(level, step.targetPos());
            case CHOP_LOG_BLOCK -> executeChopWood(level, step.targetPos());
            case MINE_ORE_BLOCK -> executeMineOre(level, step.targetPos());
            case CRAFT_USEFUL_ITEM -> executeCraft(level);
            case WANDER_EXPLORE -> executeExplore(level, snap);
        }

        if (this.activePlan != null && this.activePlan.isComplete()) {
            completePlan();
        }
    }

    private void executeGiveFoodToOwner(ServerLevel level) {
        Player owner = this.borya.getOwner();
        if (owner == null || owner.level() != level || this.shareFoodCooldown > 0) {
            this.activePlan.advanceStep();
            return;
        }
        if (this.borya.distanceToSqr(owner) > 9.0D) {
            this.navigation.moveTo(owner.blockPosition(), 1.15D, 6.25D, 2, this.borya.getLearning());
            return;
        }
        BoryaInventory inv = this.borya.getBoryaInventory();
        int slot = inv.findBestFoodSlot(this.borya.getLearning());
        if (slot < 0) {
            this.activePlan.advanceStep();
            return;
        }
        ItemStack stack = inv.getItem(slot);
        int amount = Math.min(2, stack.getCount());
        ItemStack gift = inv.removeItem(slot, amount);
        ItemEntity drop = new ItemEntity(level, this.borya.getX(), this.borya.getEyeY() - 0.2D, this.borya.getZ(), gift);
        Vec3 push = owner.position().subtract(this.borya.position()).normalize().scale(0.25D);
        drop.setDeltaMovement(push.x, 0.2D, push.z);
        drop.setPickUpDelay(10);
        level.addFreshEntity(drop);

        this.shareFoodCooldown = 600;
        this.borya.triggerHappyJump();
        this.borya.getRelationships().onHelpedPlayerOrRevived();
        sayTracked(level, DialogueContext.Situation.SHARED_FOOD_WITH_OWNER, "");
        this.activePlan.advanceStep();
    }

    private void executeHuntFood(ServerLevel level, @Nullable BlockPos targetPos) {
        AABB box = targetPos != null ? new AABB(targetPos).inflate(10.0D) : this.borya.getBoundingBox().inflate(14.0D);
        Animal prey = level.getEntitiesOfClass(Animal.class, box,
                        a -> a.isAlive() && !a.isBaby() && (a.getType() == EntityType.COW
                                || a.getType() == EntityType.PIG
                                || a.getType() == EntityType.SHEEP
                                || a.getType() == EntityType.CHICKEN))
                .stream()
                .min(Comparator.comparingDouble(a -> a.distanceToSqr(this.borya)))
                .orElse(null);

        if (prey == null) {
            this.activePlan.advanceStep();
            return;
        }

        this.borya.equipBestGearFromInventory();
        if (this.borya.distanceToSqr(prey) > 5.0D) {
            BoryaNavigation.MoveStatus st = this.navigation.moveTo(
                    prey.blockPosition(), 1.22D, 4.0D, 3, this.borya.getLearning());
            if (st == BoryaNavigation.MoveStatus.STUCK_ABORTED) {
                handleStepFailure("добыча убежала");
            }
        } else if (this.borya.tickCount % 16 == 0) {
            this.borya.doHurtTarget(level, prey);
            this.borya.swing(InteractionHand.MAIN_HAND);
            if (!prey.isAlive()) {
                pickupVeryCloseDrops(level);
                sayTracked(level, DialogueContext.Situation.HUNTED_FOR_FOOD, "");
                this.borya.getMemory().addEpisode(level.getGameTime(), "food", "Добыл еду сам", prey.blockPosition(), 2);
                this.activePlan.advanceStep();
            }
        }
    }

    private void executePeekInChest(ServerLevel level, @Nullable BlockPos chestPos) {
        if (chestPos == null) {
            this.activePlan.advanceStep();
            return;
        }
        if (this.borya.blockPosition().distSqr(chestPos) > 9.0D) {
            this.navigation.moveTo(chestPos, 1.05D, 4.0D, 2, this.borya.getLearning());
            return;
        }
        BlockState state = level.getBlockState(chestPos);
        if (!(state.getBlock() instanceof ChestBlock) || !(level.getBlockEntity(chestPos) instanceof Container chest)) {
            this.activePlan.advanceStep();
            return;
        }

        if (this.chestPeekTicks <= 0) {
            this.navigation.reset();
            this.openedChestPos = chestPos;
            this.chestPeekTicks = 45;
            this.borya.setCuriousCrouching(true);
            this.borya.setMoodCode(5);
            level.blockEvent(chestPos, state.getBlock(), 1, 1);
            level.playSound(null, chestPos, SoundEvents.CHEST_OPEN, this.borya.getSoundSource(), 0.7F, 1.1F);
            return;
        }

        this.chestPeekTicks--;
        this.borya.getLookControl().setLookAt(chestPos.getX() + 0.5D, chestPos.getY() + 0.5D, chestPos.getZ() + 0.5D, 25.0F, 30.0F);

        if (this.chestPeekTicks == 15) {
            boolean tookFood = false;
            boolean tookTool = false;
            boolean hasAnything = false;
            BoryaInventory inv = this.borya.getBoryaInventory();
            boolean needFood = this.borya.getNeeds().get(NeedType.HUNGER) < 60.0D
                    && inv.findBestFoodSlot(this.borya.getLearning()) < 0;
            boolean needPick = !inv.hasPickaxe();
            boolean needAxe = !inv.hasAxe();

            for (int i = 0; i < chest.getContainerSize(); i++) {
                ItemStack s = chest.getItem(i);
                if (s.isEmpty()) continue;
                hasAnything = true;
                if (needFood && !tookFood && s.get(DataComponents.FOOD) != null) {
                    ItemStack taken = chest.removeItem(i, Math.min(3, s.getCount()));
                    inv.addItem(taken);
                    chest.setChanged();
                    tookFood = true;
                } else if (needPick && !tookTool && s.is(ItemTags.PICKAXES)) {
                    inv.addItem(chest.removeItem(i, 1));
                    chest.setChanged();
                    tookTool = true;
                } else if (needAxe && !tookTool && s.is(ItemTags.AXES)) {
                    inv.addItem(chest.removeItem(i, 1));
                    chest.setChanged();
                    tookTool = true;
                }
            }

            if (tookFood) {
                sayTracked(level, DialogueContext.Situation.CHEST_TOOK_FOOD, "");
            } else if (tookTool) {
                sayTracked(level, DialogueContext.Situation.INSPECT_CHEST, "took_tool");
            } else {
                sayTracked(level, DialogueContext.Situation.INSPECT_CHEST, hasAnything ? "full" : "empty");
            }
            this.borya.equipBestGearFromInventory();
        }

        if (this.chestPeekTicks <= 0) {
            closeOpenedChest(level);
            this.borya.setCuriousCrouching(false);
            this.borya.getNeeds().onCompletedAutonomousTask();
            this.activePlan.advanceStep();
        }
    }

    private void closeOpenedChest(ServerLevel level) {
        if (this.openedChestPos != null) {
            BlockState st = level.getBlockState(this.openedChestPos);
            if (st.getBlock() instanceof ChestBlock) {
                level.blockEvent(this.openedChestPos, st.getBlock(), 1, 0);
                level.playSound(null, this.openedChestPos, SoundEvents.CHEST_CLOSE, this.borya.getSoundSource(), 0.65F, 1.05F);
            }
            this.openedChestPos = null;
        }
        this.chestPeekTicks = 0;
    }

    private void executeCombat(ServerLevel level) {
        AABB box = this.borya.getBoundingBox().inflate(12.0D, 4.0D, 12.0D);
        Monster target = level.getEntitiesOfClass(Monster.class, box, Monster::isAlive)
                .stream()
                .min(Comparator.comparingDouble(m -> m.distanceToSqr(this.borya)))
                .orElse(null);

        if (target == null) {
            completePlan();
            return;
        }

        this.borya.equipBestGearFromInventory();
        double distSq = this.borya.distanceToSqr(target);
        if (distSq > 5.5D) {
            BoryaNavigation.MoveStatus st = this.navigation.moveTo(
                    target.blockPosition(), 1.22D, 4.5D, BoryaConfig.MAX_PLAN_RETRIES.get(), this.borya.getLearning()
            );
            if (st == BoryaNavigation.MoveStatus.STUCK_ABORTED) {
                handleStepFailure("враг недосягаем");
            }
        } else if (this.borya.tickCount % 16 == 0) {
            this.borya.doHurtTarget(level, target);
            this.borya.swing(InteractionHand.MAIN_HAND);
            if (!target.isAlive()) {
                this.borya.getSkills().grantXp(SkillBranch.FRIENDSHIP, 12);
                this.borya.getRelationships().onHelpedPlayerOrRevived();
                this.borya.getMemory().addEpisode(level.getGameTime(), "combat",
                        "Защитил владельца от монстра", target.blockPosition(), 4);
                completePlan();
            }
        }
    }

    private void executeEat(ServerLevel level) {
        BoryaInventory inv = this.borya.getBoryaInventory();
        int slot = inv.findBestFoodSlot(this.borya.getLearning());
        if (slot < 0) {
            handleStepFailure("нет еды в рюкзаке");
            return;
        }
        ItemStack stack = inv.getItem(slot);
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food == null) {
            handleStepFailure("предмет несъедобен");
            return;
        }
        this.borya.getNeeds().onAteFood(food.nutrition());
        this.borya.heal(Math.min(4.0F, food.nutrition() * 0.5F));
        inv.removeItem(slot, 1);
        level.playSound(null, this.borya.getX(), this.borya.getY(), this.borya.getZ(),
                SoundEvents.CAT_EAT, this.borya.getSoundSource(), 0.85F, 1.0F);
        this.borya.getMemory().addEpisode(level.getGameTime(), "needs", "Подкрепился", this.borya.blockPosition(), 1);
        this.activePlan.advanceStep();
    }

    private void executeRest(ServerLevel level, WorldSnapshot snap, @Nullable BlockPos stepBedPos) {
        BlockPos bedPos = this.borya.getMemory().getBed(snap.dimensionId())
                .map(KnownLocation::toBlockPos)
                .orElse(stepBedPos != null ? stepBedPos : snap.nearestBedPos());

        if (bedPos != null && this.borya.blockPosition().distSqr(bedPos) > 2.25D) {
            this.borya.setSleepingOnBed(false);
            BoryaNavigation.MoveStatus st = this.navigation.moveTo(bedPos, 1.12D, 2.25D, 4, this.borya.getLearning());
            if (st == BoryaNavigation.MoveStatus.STUCK_ABORTED) {
                bedPos = null;
            } else {
                return;
            }
        }

        this.navigation.reset();
        if (bedPos != null && level.getBlockState(bedPos).getBlock() instanceof BedBlock) {
            double bx = bedPos.getX() + 0.5D;
            double by = bedPos.getY() + 0.5625D;
            double bz = bedPos.getZ() + 0.5D;
            if (this.borya.distanceToSqr(bx, by, bz) > 0.25D) {
                this.borya.snapTo(bx, by, bz, this.borya.getYRot(), 0.0F);
            }
        }

        this.currentState = (snap.isNight() || snap.ownerSleeping() || bedPos != null) ? BoryaState.SLEEPING : BoryaState.RESTING;
        this.borya.setSleepingOnBed(true);
        this.borya.setMoodCode(4);

        if (this.borya.tickCount % 20 == 0) {
            this.borya.getNeeds().add(NeedType.FATIGUE, -6.5D);
            this.borya.getNeeds().add(NeedType.REST, +7.0D);
            if (this.borya.getSkills().isUnlocked(SkillNode.FRIEND_QUICK_RECOVERY)) {
                this.borya.heal(1.0F);
            }
        }
        if (!snap.ownerSleeping() && !snap.isNight()
                && this.borya.getNeeds().get(NeedType.FATIGUE) <= 15.0D
                && this.ticksOnCurrentGoal >= 100) {
            this.borya.setSleepingOnBed(false);
            this.activePlan.advanceStep();
        }
    }

    private void executeFollow() {
        Player owner = this.borya.getOwner();
        if (owner == null || owner.level() != this.borya.level()) {
            completePlan();
            return;
        }
        double dist = this.borya.distanceTo(owner);
        if (dist <= BoryaConfig.STOP_FOLLOW_DISTANCE.get()) {
            this.navigation.reset();
            completePlan();
            return;
        }
        double speed = dist >= BoryaConfig.SPRINT_FOLLOW_DISTANCE.get() ? 1.25D : 1.05D;
        BoryaNavigation.MoveStatus st = this.navigation.moveTo(
                owner.blockPosition(), speed,
                BoryaConfig.STOP_FOLLOW_DISTANCE.get() * BoryaConfig.STOP_FOLLOW_DISTANCE.get(),
                BoryaConfig.MAX_PLAN_RETRIES.get(), this.borya.getLearning()
        );
        if (st == BoryaNavigation.MoveStatus.STUCK_ABORTED) {
            handleStepFailure("потерян путь к владельцу");
        }
    }

    private void executePickup(ServerLevel level) {
        AABB box = this.borya.getBoundingBox().inflate(3.5D);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, box, e -> e.isAlive() && !e.getItem().isEmpty());
        boolean picked = false;
        for (ItemEntity drop : drops) {
            ItemStack leftover = this.borya.getBoryaInventory().addItem(drop.getItem());
            if (leftover.isEmpty()) {
                drop.discard();
                picked = true;
            } else if (leftover.getCount() < drop.getItem().getCount()) {
                drop.setItem(leftover);
                picked = true;
            }
        }
        if (picked) {
            this.borya.equipBestGearFromInventory();
            this.borya.getSkills().grantXp(SkillBranch.EXPLORATION, 4);
        }
        this.activePlan.advanceStep();
    }

    private void executeStoreInChest(ServerLevel level, @Nullable BlockPos chestPos) {
        if (chestPos == null) {
            this.activePlan.advanceStep();
            return;
        }
        if (!(level.getBlockEntity(chestPos) instanceof Container chest)) {
            handleStepFailure("сундук недоступен");
            return;
        }

        BoryaInventory inv = this.borya.getBoryaInventory();
        int movedStacks = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty() || shouldKeepItem(stack)) {
                continue;
            }
            ItemStack remaining = insertIntoContainer(chest, stack.copy());
            if (remaining.getCount() < stack.getCount()) {
                inv.setItem(i, remaining);
                movedStacks++;
            }
        }
        if (movedStacks > 0) {
            chest.setChanged();
            this.borya.getLearning().learnChestRole(chestPos, "storage");
            this.borya.getMemory().addEpisode(level.getGameTime(), "inventory",
                    "Сложил лишние ресурсы в сундук", chestPos, 2);
        }
        this.activePlan.advanceStep();
    }

    private void executeHarvest(ServerLevel level, @Nullable BlockPos cropPos) {
        if (cropPos == null) {
            handleStepFailure("грядка не найдена");
            return;
        }
        BlockState state = level.getBlockState(cropPos);
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) {
            this.activePlan.advanceStep();
            return;
        }

        List<ItemStack> drops = Block.getDrops(state, level, cropPos, null, this.borya, ItemStack.EMPTY);
        level.destroyBlock(cropPos, false, this.borya);
        for (ItemStack drop : drops) {
            ItemStack rem = this.borya.getBoryaInventory().addItem(drop);
            if (!rem.isEmpty()) {
                Block.popResource(level, cropPos, rem);
            }
        }

        if (this.borya.getSkills().isUnlocked(SkillNode.FARMING_REPLANT)) {
            if (this.borya.getBoryaInventory().consumeItem(Items.WHEAT_SEEDS, 1)) {
                level.setBlock(cropPos, Blocks.WHEAT.defaultBlockState(), 3);
            } else if (this.borya.getBoryaInventory().consumeItem(Items.CARROT, 1)) {
                level.setBlock(cropPos, Blocks.CARROTS.defaultBlockState(), 3);
            } else if (this.borya.getBoryaInventory().consumeItem(Items.POTATO, 1)) {
                level.setBlock(cropPos, Blocks.POTATOES.defaultBlockState(), 3);
            }
        }

        this.borya.getSkills().grantXp(SkillBranch.FARMING, 12);
        this.borya.getNeeds().onCompletedAutonomousTask();
        sayTracked(level, DialogueContext.Situation.FARMING_DONE, "");
        this.borya.getMemory().addEpisode(level.getGameTime(), "farming", "Собрал спелый урожай", cropPos, 3);
        this.activePlan.advanceStep();
    }

    private void executeFeedAnimal(ServerLevel level, @Nullable BlockPos animalPos) {
        AABB box = animalPos != null
                ? new AABB(animalPos).inflate(4.0D)
                : this.borya.getBoundingBox().inflate(5.0D);
        Animal animal = level.getEntitiesOfClass(Animal.class, box,
                        a -> a.isAlive() && !a.isBaby() && a.canFallInLove())
                .stream()
                .findFirst()
                .orElse(null);

        if (animal == null) {
            this.activePlan.advanceStep();
            return;
        }

        BoryaInventory inv = this.borya.getBoryaInventory();
        int foodSlot = inv.findFirstSlot(animal::isFood);
        if (foodSlot < 0) {
            handleStepFailure("нет корма для животного");
            return;
        }

        inv.removeItem(foodSlot, 1);
        animal.setInLove(this.borya.getOwner());
        this.borya.getSkills().grantXp(SkillBranch.HUSBANDRY, 14);
        this.borya.getNeeds().onCompletedAutonomousTask();
        this.borya.getMemory().addEpisode(level.getGameTime(), "husbandry",
                "Покормил животное", animal.blockPosition(), 3);
        this.activePlan.advanceStep();
    }

    private void executeChopWood(ServerLevel level, @Nullable BlockPos basePos) {
        if (basePos == null || this.logsChoppedInPlan >= 4) {
            this.activePlan.advanceStep();
            return;
        }
        this.borya.equipAxeFromInventory();

        BlockPos targetLog = null;
        for (int dy = 0; dy <= 4; dy++) {
            BlockPos p = basePos.above(dy);
            if (level.getBlockState(p).is(BlockTags.LOGS)) {
                targetLog = p;
                break;
            }
        }
        if (targetLog == null) {
            this.activePlan.advanceStep();
            return;
        }

        this.borya.getLookControl().setLookAt(targetLog.getX() + 0.5D, targetLog.getY() + 0.5D, targetLog.getZ() + 0.5D, 25.0F, 30.0F);
        BlockState st = level.getBlockState(targetLog);
        BreakResult res = stepBreakBlock(level, targetLog, st, false);
        if (res == BreakResult.BROKEN) {
            List<ItemStack> drops = Block.getDrops(st, level, targetLog, null, this.borya, this.borya.getMainHandItem());
            level.destroyBlock(targetLog, false, this.borya);
            for (ItemStack d : drops) {
                if (this.logsChoppedInPlan % 2 == 0) {
                    Block.popResource(level, this.borya.blockPosition(), d);
                } else {
                    ItemStack rem = this.borya.getBoryaInventory().addItem(d);
                    if (!rem.isEmpty()) Block.popResource(level, targetLog, rem);
                }
            }
            this.logsChoppedInPlan++;
            this.borya.getSkills().grantXp(SkillBranch.CRAFTING, 6);
            if (this.logsChoppedInPlan >= 4) {
                this.borya.getNeeds().onCompletedAutonomousTask();
                sayTracked(level, DialogueContext.Situation.CHOPPING_WOOD, "");
                this.borya.getMemory().addEpisode(level.getGameTime(), "wood", "Нарубил дерева", basePos, 2);
                this.activePlan.advanceStep();
            }
        } else if (res == BreakResult.IMPOSSIBLE) {
            this.activePlan.advanceStep();
        }
    }

    private void executeMineOre(ServerLevel level, @Nullable BlockPos orePos) {
        if (orePos == null || !this.borya.getBoryaInventory().hasPickaxe()) {
            handleStepFailure("нет руды или кирки");
            return;
        }
        BlockState state = level.getBlockState(orePos);
        if (!(state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES) || state.is(BlockTags.COPPER_ORES))) {
            this.activePlan.advanceStep();
            return;
        }

        this.borya.equipPickaxeFromInventory();
        this.borya.getLookControl().setLookAt(orePos.getX() + 0.5D, orePos.getY() + 0.5D, orePos.getZ() + 0.5D, 25.0F, 30.0F);
        BreakResult res = stepBreakBlock(level, orePos, state, true);
        if (res == BreakResult.WRONG_TOOL) {
            handleStepFailure("нужна кирка получше для этой руды");
            return;
        }
        if (res == BreakResult.BROKEN) {
            ItemStack tool = this.borya.getMainHandItem();
            List<ItemStack> drops = Block.getDrops(state, level, orePos, level.getBlockEntity(orePos), this.borya, tool);
            level.destroyBlock(orePos, false, this.borya);
            for (ItemStack drop : drops) {
                if (this.borya.getSkills().isUnlocked(SkillNode.MINE_EXTRA_DROP) && this.borya.getRandom().nextFloat() < 0.25F) {
                    drop.grow(1);
                }
                ItemStack rem = this.borya.getBoryaInventory().addItem(drop);
                if (!rem.isEmpty()) {
                    Block.popResource(level, orePos, rem);
                }
            }
            this.borya.getSkills().grantXp(SkillBranch.MINING, 15);
            this.borya.getNeeds().onCompletedAutonomousTask();
            sayTracked(level, DialogueContext.Situation.MINING_TOGETHER, "");
            this.borya.getMemory().addEpisode(level.getGameTime(), "mining", "Добыл руду", orePos, 3);
            this.activePlan.advanceStep();
        }
    }

    private void executeCraft(ServerLevel level) {
        BoryaInventory inv = this.borya.getBoryaInventory();
        boolean adv = this.borya.getSkills().isUnlocked(SkillNode.CRAFT_ARMOR_REPAIR);

        if (adv && !inv.hasPickaxe() && tryCraftRecipe(level, inv, Items.IRON_PICKAXE, 3, 3, List.of(
                new ItemStack(Items.IRON_INGOT), new ItemStack(Items.IRON_INGOT), new ItemStack(Items.IRON_INGOT),
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY), "Железная кирка")) {
            finishCraft(); return;
        }
        if (adv && !inv.hasPickaxe() && tryCraftRecipe(level, inv, Items.STONE_PICKAXE, 3, 3, List.of(
                new ItemStack(Items.COBBLESTONE), new ItemStack(Items.COBBLESTONE), new ItemStack(Items.COBBLESTONE),
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY), "Каменная кирка")) {
            finishCraft(); return;
        }
        if (adv && !inv.hasAxe() && tryCraftRecipe(level, inv, Items.STONE_AXE, 3, 3, List.of(
                new ItemStack(Items.COBBLESTONE), new ItemStack(Items.COBBLESTONE), ItemStack.EMPTY,
                new ItemStack(Items.COBBLESTONE), new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY), "Каменный топор")) {
            finishCraft(); return;
        }
        if (adv && !inv.hasWeapon() && tryCraftRecipe(level, inv, Items.STONE_SWORD, 1, 3, List.of(
                new ItemStack(Items.COBBLESTONE), new ItemStack(Items.COBBLESTONE), new ItemStack(Items.STICK)), "Каменный меч")) {
            finishCraft(); return;
        }
        if (adv && inv.countItem(Items.FURNACE) == 0 && tryCraftRecipe(level, inv, Items.FURNACE, 3, 3, List.of(
                new ItemStack(Items.COBBLESTONE), new ItemStack(Items.COBBLESTONE), new ItemStack(Items.COBBLESTONE),
                new ItemStack(Items.COBBLESTONE), ItemStack.EMPTY, new ItemStack(Items.COBBLESTONE),
                new ItemStack(Items.COBBLESTONE), new ItemStack(Items.COBBLESTONE), new ItemStack(Items.COBBLESTONE)), "Печь")) {
            finishCraft(); return;
        }
        if (adv && inv.countItem(Items.SHIELD) == 0 && tryCraftRecipe(level, inv, Items.SHIELD, 3, 3, List.of(
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.IRON_INGOT), new ItemStack(Items.OAK_PLANKS),
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS),
                ItemStack.EMPTY, new ItemStack(Items.OAK_PLANKS), ItemStack.EMPTY), "Щит")) {
            finishCraft(); return;
        }
        if (!inv.hasPickaxe() && tryCraftRecipe(level, inv, Items.WOODEN_PICKAXE, 3, 3, List.of(
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS),
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY), "Деревянная кирка")) {
            finishCraft(); return;
        }
        if (!inv.hasAxe() && tryCraftRecipe(level, inv, Items.WOODEN_AXE, 3, 3, List.of(
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), ItemStack.EMPTY,
                new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.STICK), ItemStack.EMPTY,
                ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY), "Деревянный топор")) {
            finishCraft(); return;
        }
        if (tryCraftRecipe(level, inv, Items.OAK_PLANKS, 1, 1, List.of(new ItemStack(Items.OAK_LOG)), "Дубовые доски")
                || tryCraftRecipe(level, inv, Items.BIRCH_PLANKS, 1, 1, List.of(new ItemStack(Items.BIRCH_LOG)), "Берёзовые доски")
                || tryCraftRecipe(level, inv, Items.SPRUCE_PLANKS, 1, 1, List.of(new ItemStack(Items.SPRUCE_LOG)), "Еловые доски")
                || tryCraftRecipe(level, inv, Items.STICK, 1, 2, List.of(new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS)), "Палки")
                || tryCraftRecipe(level, inv, Items.TORCH, 1, 2, List.of(new ItemStack(Items.COAL), new ItemStack(Items.STICK)), "Факелы")
                || tryCraftRecipe(level, inv, Items.BREAD, 3, 1, List.of(new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT)), "Хлеб")
                || (inv.countItem(Items.CRAFTING_TABLE) == 0 && tryCraftRecipe(level, inv, Items.CRAFTING_TABLE, 2, 2,
                List.of(new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS)), "Верстак"))) {
            finishCraft();
            return;
        }
        handleStepFailure("недостаточно материалов для крафта");
    }

    private void finishCraft() {
        this.borya.getSkills().grantXp(SkillBranch.CRAFTING, 15);
        this.borya.getNeeds().onCompletedAutonomousTask();
        this.borya.equipBestGearFromInventory();
        this.activePlan.advanceStep();
    }

    private boolean canCraftAnything() {
        if (!this.borya.getSkills().isUnlocked(SkillNode.CRAFT_BASIC_TOOLS)) {
            return false;
        }
        BoryaInventory inv = this.borya.getBoryaInventory();
        return inv.countItem(Items.WHEAT) >= 3
                || (inv.countItem(Items.COAL) >= 1 && inv.countItem(Items.STICK) >= 1)
                || inv.countItem(Items.OAK_LOG) >= 1
                || inv.countItem(Items.BIRCH_LOG) >= 1
                || inv.countItem(Items.SPRUCE_LOG) >= 1
                || (!inv.hasPickaxe() && inv.countItem(Items.OAK_PLANKS) >= 3 && inv.countItem(Items.STICK) >= 2)
                || (this.borya.getSkills().isUnlocked(SkillNode.CRAFT_ARMOR_REPAIR) && inv.countItem(Items.COBBLESTONE) >= 8);
    }

    private boolean tryCraftRecipe(
            ServerLevel level,
            BoryaInventory inv,
            Item expected,
            int w,
            int h,
            List<ItemStack> grid,
            String ruName
    ) {
        for (ItemStack req : grid) {
            if (req.isEmpty()) continue;
            int needed = (int) grid.stream().filter(s -> !s.isEmpty() && s.is(req.getItem())).count();
            if (inv.countItem(req.getItem()) < needed) {
                return false;
            }
        }
        CraftingInput input = CraftingInput.of(w, h, grid);
        var recipeOpt = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (recipeOpt.isEmpty()) {
            return false;
        }
        ItemStack result = recipeOpt.get().value().assemble(input, level.registryAccess());
        if (result.isEmpty() || !result.is(expected)) {
            return false;
        }
        for (ItemStack req : grid) {
            if (!req.isEmpty()) {
                inv.consumeItem(req.getItem(), 1);
            }
        }
        inv.addItem(result);
        sayTracked(level, DialogueContext.Situation.CRAFTING_DONE, ruName);
        this.borya.getMemory().addEpisode(level.getGameTime(), "crafting", "Смастерил: " + ruName, this.borya.blockPosition(), 3);
        return true;
    }

    private void executeExplore(ServerLevel level, WorldSnapshot snap) {
        if (this.exploreTarget == null) {
            this.exploreTarget = pickCuriousExploreTarget(level, snap);
        }
        BoryaNavigation.MoveStatus st = this.navigation.moveTo(
                this.exploreTarget, 1.0D, 4.0D, 2, this.borya.getLearning()
        );
        if (st == BoryaNavigation.MoveStatus.ARRIVED) {
            this.borya.getNeeds().onExploredNewArea();
            this.borya.getSkills().grantXp(SkillBranch.EXPLORATION, 8);
            this.borya.getMemory().rememberLocation("POI", snap.dimensionId(), this.exploreTarget, "Разведанное место", 2);
            this.exploreTarget = null;
            this.activePlan.advanceStep();
        } else if (st == BoryaNavigation.MoveStatus.STUCK_ABORTED) {
            this.exploreTarget = null;
            handleStepFailure("преграда при осмотре");
        }
    }

    private BlockPos pickCuriousExploreTarget(ServerLevel level, WorldSnapshot snap) {
        if (snap.nearestFlowerPos() != null && this.borya.getRandom().nextFloat() < 0.35F) {
            return snap.nearestFlowerPos();
        }
        if (snap.nearestBreedableAnimalPos() != null && this.borya.getRandom().nextFloat() < 0.35F) {
            return snap.nearestBreedableAnimalPos();
        }
        if (snap.nearestCraftingTablePos() != null && this.borya.getRandom().nextFloat() < 0.25F) {
            return snap.nearestCraftingTablePos();
        }

        BlockPos base = snap.ownerPresent() && snap.ownerPos() != null && snap.distanceToOwner() > 14.0D
                ? snap.ownerPos()
                : snap.boryaPos();
        for (int attempt = 0; attempt < 8; attempt++) {
            int dx = this.borya.getRandom().nextInt(15) - 7;
            int dz = this.borya.getRandom().nextInt(15) - 7;
            if (Math.abs(dx) < 3 && Math.abs(dz) < 3) continue;
            for (int dy = 2; dy >= -2; dy--) {
                BlockPos candidate = base.offset(dx, dy, dz);
                if (level.getBlockState(candidate).isAir()
                        && level.getBlockState(candidate.above()).isAir()
                        && level.getBlockState(candidate.below()).blocksMotion()
                        && !level.getFluidState(candidate).isSource()) {
                    return candidate;
                }
            }
        }
        return snap.boryaPos().offset(4, 0, 4);
    }

    private void handleStepFailure(String reason) {
        if (this.activePlan != null) {
            this.activePlan.recordFailure();
        }
        this.borya.getMemory().setLastFailureReason(reason);
        this.diagnostics.recordStuck(this.currentGoal.name() + ": " + reason);
        this.diagnostics.recordPlanAbandoned(this.currentGoal.getRuTitle());
        this.borya.say(DialogueContext.Situation.TASK_FAILED, reason);
        this.activePlan = null;
        this.playerRequestedGoal = null;
        this.exploreTarget = null;
        this.logsChoppedInPlan = 0;
        if (this.borya.level() instanceof ServerLevel sl) {
            resetBreaking(sl);
        }
        this.currentGoal = GoalType.IDLE_OBSERVE;
        this.currentState = BoryaState.IDLE;
        this.navigation.reset();
        if (BoryaConfig.DIAGNOSTIC_LOGGING.get()) {
            BoryaMod.LOGGER.info("Borya abandoned plan due to: {}", reason);
        }
    }

    private void completePlan() {
        this.diagnostics.recordPlanCompleted(this.currentGoal.getRuTitle());
        if (this.currentGoal == this.playerRequestedGoal) {
            this.playerRequestedGoal = null;
        }
        this.exploreTarget = null;
        this.logsChoppedInPlan = 0;
        this.activePlan = null;
    }

    private BlockPos computeSafeRetreatPos(WorldSnapshot snap) {
        Player owner = this.borya.getOwner();
        if (owner != null && owner.isAlive() && !snap.dangerExplosiveOrBeeNearby()
                && snap.distanceToOwner() < 12.0D) {
            Vec3 look = owner.getLookAngle();
            int bx = (int) Math.round(owner.getX() - look.x * 2.2D);
            int bz = (int) Math.round(owner.getZ() - look.z * 2.2D);
            return new BlockPos(bx, owner.getBlockY(), bz);
        }
        BlockPos origin = snap.boryaPos();
        BlockPos hostile = snap.nearestHostilePos();
        if (hostile == null) {
            return origin;
        }
        int dx = Integer.compare(origin.getX(), hostile.getX());
        int dz = Integer.compare(origin.getZ(), hostile.getZ());
        if (dx == 0 && dz == 0) {
            dx = 1;
        }
        return origin.offset(dx * 8, 0, dz * 8);
    }

    private void updateSittingPose(WorldSnapshot snap) {
        if (this.borya.isSleepingOnBed() || this.borya.isCuriousCrouching() || this.happyJumpTicks > 0 || this.burrowTicks > 0) {
            this.idleStillTicks = 0;
            this.borya.setSittingPose(false);
            return;
        }
        boolean stationary = this.borya.getNavigation().isDone() && this.borya.getDeltaMovement().horizontalDistanceSqr() < 0.002D;
        if (this.currentState == BoryaState.WAITING) {
            this.borya.setSittingPose(true);
        } else if (this.currentState == BoryaState.IDLE && stationary) {
            this.idleStillTicks++;
            this.borya.setSittingPose(this.idleStillTicks > 40);
        } else {
            this.idleStillTicks = 0;
            this.borya.setSittingPose(false);
        }
    }

    private boolean handlePanicBurrow(ServerLevel level, WorldSnapshot snap) {
        if (this.burrowCooldown > 0) this.burrowCooldown--;
        if (this.burrowTicks > 0) {
            this.burrowTicks--;
            this.navigation.reset();
            this.borya.setMoodCode(2);
            this.borya.setCuriousCrouching(true);
            if ((!snap.creeperOrSpiderNearby() && snap.hostileCount() == 0) || this.burrowTicks == 0) {
                if (this.burrowCapPos != null && !level.getBlockState(this.burrowCapPos).isAir()) {
                    level.destroyBlock(this.burrowCapPos, true, this.borya);
                }
                this.burrowCapPos = null;
                this.burrowTicks = 0;
                this.borya.setCuriousCrouching(false);
                this.borya.getJumpControl().jump();
            }
            return true;
        }

        if (snap.creeperOrSpiderNearby() && this.currentState == BoryaState.FLEEING
                && this.burrowCooldown <= 0 && this.borya.onGround()) {
            BlockPos pos = this.borya.blockPosition();
            BlockPos under = pos.below();
            BlockState underState = level.getBlockState(under);
            if ((underState.is(BlockTags.DIRT) || underState.is(BlockTags.SAND))
                    && level.getBlockState(under.below()).blocksMotion()
                    && level.getBlockState(pos.above()).isAir()) {
                level.destroyBlock(under, false, this.borya);
                this.borya.snapTo(under.getX() + 0.5D, under.getY(), under.getZ() + 0.5D,
                        this.borya.getYRot(), this.borya.getXRot());
                BlockPos capPos = under.above(2);
                level.setBlock(capPos, underState, 3);
                this.burrowCapPos = capPos;
                this.burrowTicks = 120;
                this.burrowCooldown = 400;
                this.borya.setMoodCode(2);
                this.borya.setCuriousCrouching(true);
                sayTracked(level, DialogueContext.Situation.BURROW_HIDE, "");
                return true;
            }
        }
        return false;
    }

    public void startHappyJump() {
        this.happyJumpTicks = 30;
    }

    private static boolean shouldKeepItem(ItemStack stack) {
        return stack.get(DataComponents.FOOD) != null
                || stack.is(ItemTags.PICKAXES)
                || stack.is(ItemTags.SWORDS)
                || stack.is(ItemTags.AXES)
                || stack.is(Items.TORCH)
                || stack.is(Items.SHIELD);
    }

    private static ItemStack insertIntoContainer(Container chest, ItemStack incoming) {
        ItemStack rem = incoming.copy();
        for (int i = 0; i < chest.getContainerSize() && !rem.isEmpty(); i++) {
            ItemStack slot = chest.getItem(i);
            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, rem)) {
                int space = Math.min(slot.getMaxStackSize(), chest.getMaxStackSize()) - slot.getCount();
                if (space > 0) {
                    int move = Math.min(space, rem.getCount());
                    slot.grow(move);
                    rem.shrink(move);
                }
            }
        }
        for (int i = 0; i < chest.getContainerSize() && !rem.isEmpty(); i++) {
            if (chest.getItem(i).isEmpty()) {
                int move = Math.min(rem.getMaxStackSize(), rem.getCount());
                chest.setItem(i, rem.copyWithCount(move));
                rem.shrink(move);
            }
        }
        return rem;
    }

    public void requestGoal(@Nullable GoalType goal) {
        this.playerRequestedGoal = goal;
        this.activePlan = null;
        this.exploreTarget = null;
        this.logsChoppedInPlan = 0;
        this.decisionCooldown = 0;
        this.borya.setSleepingOnBed(false);
        stopCuriousInspection();
        if (this.borya.level() instanceof ServerLevel sl) {
            resetBreaking(sl);
        }
        this.ticksOnCurrentGoal = BoryaConfig.MIN_GOAL_HOLD_TICKS.get();
    }

    public void resetStuckState() {
        this.navigation.reset();
        this.activePlan = null;
        this.exploreTarget = null;
        this.logsChoppedInPlan = 0;
        this.playerRequestedGoal = null;
        this.currentGoal = GoalType.IDLE_OBSERVE;
        this.currentState = BoryaState.IDLE;
        this.borya.setSleepingOnBed(false);
        stopCuriousInspection();
        if (this.borya.level() instanceof ServerLevel sl) {
            resetBreaking(sl);
        }
        this.decisionCooldown = 0;
    }

    public BoryaState getCurrentState() {
        return this.currentState;
    }

    public GoalType getCurrentGoal() {
        return this.currentGoal;
    }

    public PerceptionSystem getPerception() {
        return this.perception;
    }

    public BoryaDiagnostics getDiagnostics() {
        return this.diagnostics;
    }

    public boolean isReadyToSleep() {
        return this.currentState == BoryaState.SLEEPING || this.currentState == BoryaState.RESTING;
    }

    public String computeNeededHint() {
        if (!this.borya.getBoryaInventory().hasPickaxe()) return "Кирка для руды";
        if (this.borya.getNeeds().get(NeedType.HUNGER) < 40.0D
                && this.borya.getBoryaInventory().findBestFoodSlot(this.borya.getLearning()) < 0) {
            return "Немного еды";
        }
        if (this.borya.getMemory().getBed(this.borya.level().dimension().identifier().toString()).isEmpty()) {
            return "Кровать в доме (нажми R)";
        }
        return "Всё в порядке!";
    }
}
