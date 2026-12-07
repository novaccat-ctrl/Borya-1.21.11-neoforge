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
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class BoryaBrain {

    private final BoryaEntity borya;
    private final PerceptionSystem perception = new PerceptionSystem();
    private final BoryaNavigation navigation;
    private final BoryaDiagnostics diagnostics = new BoryaDiagnostics();

    private BoryaState currentState = BoryaState.IDLE;
    private GoalType currentGoal = GoalType.IDLE_OBSERVE;
    private @Nullable GoalType playerRequestedGoal;
    private @Nullable ActionPlan activePlan;

    private long ticksOnCurrentGoal;
    private int decisionCooldown;
    private int boxedCheckCooldown;
    private int ambientReactionCooldown;
    private int staringTicks;
    private int lastHouseScore;
    private int curiousTicks;
    private int curiousCooldown;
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
            this.navigation.reset();
            return;
        }

        long t0 = System.nanoTime();
        WorldSnapshot snap = this.perception.getOrRefresh(this.borya, level, false);
        this.diagnostics.recordPerceptionTimeNs(System.nanoTime() - t0);

        if (this.borya.tickCount % 5 == 0) {
            updateEyeTracking(snap);
        }

        if (this.borya.tickCount % 20 == 0) {
            boolean activeWork = this.currentState == BoryaState.MINING
                    || this.currentState == BoryaState.WOODCUTTING
                    || this.currentState == BoryaState.FARMING
                    || this.currentState == BoryaState.COMBAT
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

        // Фаза любопытного приседания и рассматривания объекта
        if (handleCuriousInspection(snap)) {
            return;
        }

        executeCurrentPlan(level, snap);
    }

    private boolean handleCuriousInspection(WorldSnapshot snap) {
        if (this.curiousCooldown > 0) {
            this.curiousCooldown--;
        }

        boolean emergency = snap.dangerExplosiveOrBeeNearby() || snap.hostileCount() > 0
                || this.currentState == BoryaState.SLEEPING || this.currentState == BoryaState.RESTING;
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
                || (this.currentState == BoryaState.FOLLOWING && snap.distanceToOwner() <= 3.5D);
        if (!freeToInspect || this.curiousCooldown > 0) {
            return false;
        }

        Vec3 target = null;
        String detail = "";
        if (snap.ownerCrouching() && snap.ownerPos() != null && snap.distanceToOwner() <= 4.5D) {
            target = Vec3.atCenterOf(snap.ownerPos());
            detail = "crouch";
        } else if (snap.nearestFlowerPos() != null && snap.nearestFlowerPos().distSqr(snap.boryaPos()) <= 25.0D) {
            target = Vec3.atCenterOf(snap.nearestFlowerPos());
            detail = "flower";
        } else if (snap.nearestItemDropPos() != null && snap.nearestItemDropPos().distSqr(snap.boryaPos()) <= 25.0D) {
            target = Vec3.atCenterOf(snap.nearestItemDropPos());
            detail = "item";
        } else if (snap.nearestOrePos() != null && snap.nearestOrePos().distSqr(snap.boryaPos()) <= 25.0D) {
            target = Vec3.atCenterOf(snap.nearestOrePos());
            detail = "ore";
        }

        if (target != null && this.borya.getRandom().nextFloat() < 0.08F) {
            this.curiousTarget = target;
            this.curiousTicks = 55 + this.borya.getRandom().nextInt(25);
            this.curiousCooldown = 260;
            this.borya.setCuriousCrouching(true);
            this.borya.setHeadTilt((this.borya.getRandom().nextBoolean() ? 1.0F : -1.0F) * 0.24F);
            this.borya.setMoodCode(5);
            if (this.ambientReactionCooldown <= 0) {
                this.ambientReactionCooldown = 180;
                this.borya.say(DialogueContext.Situation.CURIOUS_INSPECT, detail);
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
        if (target == null && snap.nearestHostilePos() != null) {
            target = Vec3.atCenterOf(snap.nearestHostilePos());
        } else if (target == null && snap.ownerPresent() && snap.distanceToOwner() <= 10.0D && snap.ownerPos() != null) {
            target = Vec3.atCenterOf(snap.ownerPos()).add(0.0D, 1.4D, 0.0D);
        } else if (target == null && snap.nearestFlowerPos() != null) {
            target = Vec3.atCenterOf(snap.nearestFlowerPos());
        }

        if (target == null) {
            float idleSweep = (float) Math.sin(this.borya.tickCount * 0.05D) * 0.55F;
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
            // Лёгкое живое поглядывание в сторону, когда голова уже наведена ровно
            if (Math.abs(eyeX) < 0.12F && (this.borya.tickCount % 70) < 16) {
                eyeX = ((this.borya.tickCount / 70) % 2 == 0 ? 0.35F : -0.35F);
            }
            this.borya.setEyeLook(eyeX, eyeY);
        }
    }

    private void handleAmbientLiveliness(ServerLevel level, WorldSnapshot snap) {
        if (this.ambientReactionCooldown > 0) {
            this.ambientReactionCooldown -= 20;
        }

        if (snap.isNight() && !this.lastKnownNight) {
            this.borya.say(DialogueContext.Situation.NIGHT_FALL, "");
            if (snap.ownerPresent() && snap.nearHome()) {
                this.borya.getLearning().observePlayerAtHomeAtNight(true);
            }
        }
        this.lastKnownNight = snap.isNight();

        if (snap.isRaining() && !this.lastKnownRain) {
            this.borya.say(DialogueContext.Situation.RAIN_COMPLAINT, "");
        }
        this.lastKnownRain = snap.isRaining();

        if (snap.ownerLookingAtBorya()) {
            this.staringTicks += 20;
            if (this.staringTicks >= 80 && this.ambientReactionCooldown <= 0) {
                this.staringTicks = 0;
                this.ambientReactionCooldown = 240;
                this.borya.say(DialogueContext.Situation.PLAYER_STARING, "");
            }
        } else {
            this.staringTicks = 0;
        }

        if (this.ambientReactionCooldown <= 0) {
            if (this.borya.isInWater()) {
                this.ambientReactionCooldown = 220;
                this.borya.say(DialogueContext.Situation.WATER_COMPLAINT, "");
            } else if (snap.ownerEatingNearby() && this.borya.getNeeds().get(NeedType.HUNGER) < 65.0D) {
                this.ambientReactionCooldown = 200;
                this.borya.say(DialogueContext.Situation.PLAYER_EATING, "");
            } else if ("bee".equals(snap.nearbyWildlifeKind())) {
                this.ambientReactionCooldown = 160;
                this.borya.say(DialogueContext.Situation.BEE_PANIC, "");
            } else if ("ocelot".equals(snap.nearbyWildlifeKind())) {
                this.ambientReactionCooldown = 300;
                this.borya.say(DialogueContext.Situation.OCELOT_SPOTTED, "");
            } else if (snap.nearbyWildlifeKind() != null && this.borya.getRandom().nextFloat() < 0.20F) {
                this.ambientReactionCooldown = 320;
                this.borya.say(DialogueContext.Situation.WILDLIFE_SPOTTED, snap.nearbyWildlifeKind());
            }
        }

        if (this.borya.getNeeds().get(NeedType.HUNGER) < 42.0D && !snap.hasFoodInInventory()
                && snap.nearestChestPos() != null) {
            tryTakeFoodFromChest(level, snap.nearestChestPos());
        } else if (this.borya.getNeeds().get(NeedType.HUNGER) < 22.0D && !snap.hasFoodInInventory()
                && this.borya.tickCount % 400 == 0) {
            this.borya.say(DialogueContext.Situation.HUNGRY_COMPLAINT, "");
        }
    }

    private void updateMoodAndSleepState(WorldSnapshot snap) {
        boolean sleeping = this.currentState == BoryaState.SLEEPING || this.currentState == BoryaState.RESTING;
        this.borya.setSleepingOnBed(sleeping);

        if (this.curiousTicks > 0) {
            this.borya.setMoodCode(5); // любопытный
        } else if (snap.dangerExplosiveOrBeeNearby() || snap.hostileCount() > 0 || this.currentState == BoryaState.FLEEING) {
            this.borya.setMoodCode(2); // испуг
        } else if (this.borya.isInWater() || this.borya.getNeeds().get(NeedType.HUNGER) < 25.0D) {
            this.borya.setMoodCode(3); // ворчит
        } else if (this.borya.getNeeds().get(NeedType.FATIGUE) > 70.0D || sleeping) {
            this.borya.setMoodCode(4); // сонный
        } else if (snap.nearHome() || this.borya.getNeeds().get(NeedType.SOCIAL) > 75.0D) {
            this.borya.setMoodCode(1); // довольный ^ ^
        } else {
            this.borya.setMoodCode(0); // обычный
        }
    }

    public void onOwnerPlacedBuildingBlock(int cozyScore) {
        if (cozyScore >= this.lastHouseScore + 20 && cozyScore >= 40) {
            this.lastHouseScore = cozyScore;
            this.borya.say(DialogueContext.Situation.HOUSE_PROGRESS, String.valueOf(Math.min(100, cozyScore)));
        }
    }

    private void pickupVeryCloseDrops(ServerLevel level) {
        AABB box = this.borya.getBoundingBox().inflate(2.2D);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, box,
                e -> e.isAlive() && !e.getItem().isEmpty() && !e.hasPickUpDelay());
        for (ItemEntity drop : drops) {
            ItemStack copy = drop.getItem().copy();
            ItemStack rem = this.borya.getBoryaInventory().addItem(copy);
            if (rem.isEmpty()) {
                drop.discard();
                this.borya.equipBestGearFromInventory();
            } else if (rem.getCount() < copy.getCount()) {
                drop.setItem(rem);
            }
        }
    }

    private void tryTakeFoodFromChest(ServerLevel level, BlockPos chestPos) {
        if (this.borya.blockPosition().distSqr(chestPos) > 16.0D) {
            return;
        }
        if (!(level.getBlockEntity(chestPos) instanceof Container chest)) {
            return;
        }
        for (int i = 0; i < chest.getContainerSize(); i++) {
            ItemStack stack = chest.getItem(i);
            if (!stack.isEmpty() && stack.get(DataComponents.FOOD) != null) {
                ItemStack one = chest.removeItem(i, Math.min(3, stack.getCount()));
                this.borya.getBoryaInventory().addItem(one);
                chest.setChanged();
                this.borya.say(DialogueContext.Situation.CHEST_TOOK_FOOD, "");
                return;
            }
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
                this.borya.setSleepingOnBed(false);
                stopCuriousInspection();
                if (chosen == GoalType.RETURN_HOME_AND_REST) {
                    this.borya.say(DialogueContext.Situation.RETURNING_HOME, "");
                } else if (chosen == GoalType.FLEE_DANGER && !snap.dangerExplosiveOrBeeNearby()) {
                    this.borya.say(DialogueContext.Situation.DANGER_SPOTTED, "");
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
                BoryaNavigation.MoveStatus status = this.navigation.moveTo(
                        step.targetPos(),
                        this.currentGoal == GoalType.FLEE_DANGER ? 1.32D : 1.05D,
                        6.25D,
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
            case REST_OR_SLEEP -> executeRest(snap);
            case FOLLOW_OWNER -> executeFollow();
            case WAIT_IN_PLACE -> this.navigation.reset();
            case PICKUP_ITEM_DROP -> executePickup(level);
            case STORE_IN_CHEST -> executeStoreInChest(level, step.targetPos());
            case HARVEST_CROP -> executeHarvest(level, step.targetPos());
            case FEED_ANIMAL -> executeFeedAnimal(level, step.targetPos());
            case CHOP_LOG_BLOCK -> executeChopWood(level, step.targetPos());
            case MINE_ORE_BLOCK -> executeMineOre(level, step.targetPos());
            case CRAFT_USEFUL_ITEM -> executeCraft(level);
            case WANDER_EXPLORE -> executeExplore(snap);
        }

        if (this.activePlan != null && this.activePlan.isComplete()) {
            completePlan();
        }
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

    private void executeRest(WorldSnapshot snap) {
        this.navigation.reset();
        this.currentState = snap.isNight() ? BoryaState.SLEEPING : BoryaState.RESTING;
        this.borya.setSleepingOnBed(true);
        if (this.borya.tickCount % 20 == 0) {
            this.borya.getNeeds().add(NeedType.FATIGUE, -6.5D);
            this.borya.getNeeds().add(NeedType.REST, +7.0D);
            if (this.borya.getSkills().isUnlocked(SkillNode.FRIEND_QUICK_RECOVERY)) {
                this.borya.heal(1.0F);
            }
        }
        if (this.borya.getNeeds().get(NeedType.FATIGUE) <= 15.0D && !snap.isNight()) {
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
        this.borya.say(DialogueContext.Situation.FARMING_DONE, "");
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

    private void executeChopWood(ServerLevel level, @Nullable BlockPos logPos) {
        if (logPos == null) {
            this.activePlan.advanceStep();
            return;
        }
        this.borya.equipAxeFromInventory();
        int chopped = 0;
        for (int dy = 0; dy <= 4 && chopped < 4; dy++) {
            BlockPos p = logPos.above(dy);
            BlockState st = level.getBlockState(p);
            if (st.is(BlockTags.LOGS)) {
                List<ItemStack> drops = Block.getDrops(st, level, p, null, this.borya, this.borya.getMainHandItem());
                level.destroyBlock(p, false, this.borya);
                this.borya.swing(InteractionHand.MAIN_HAND);
                for (ItemStack d : drops) {
                    if (chopped % 2 == 0) {
                        Block.popResource(level, this.borya.blockPosition(), d);
                    } else {
                        ItemStack rem = this.borya.getBoryaInventory().addItem(d);
                        if (!rem.isEmpty()) Block.popResource(level, p, rem);
                    }
                }
                chopped++;
            }
        }
        if (chopped > 0) {
            this.borya.getSkills().grantXp(SkillBranch.CRAFTING, 8);
            this.borya.getNeeds().onCompletedAutonomousTask();
            this.borya.say(DialogueContext.Situation.CHOPPING_WOOD, "");
            this.borya.getMemory().addEpisode(level.getGameTime(), "wood", "Нарубил дерева", logPos, 2);
        }
        this.activePlan.advanceStep();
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
        ItemStack tool = this.borya.getMainHandItem();
        List<ItemStack> drops = Block.getDrops(state, level, orePos, level.getBlockEntity(orePos), this.borya, tool);
        level.destroyBlock(orePos, false, this.borya);
        this.borya.swing(InteractionHand.MAIN_HAND);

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
        this.borya.say(DialogueContext.Situation.MINING_TOGETHER, "");
        this.borya.getMemory().addEpisode(level.getGameTime(), "mining", "Добыл руду", orePos, 3);
        this.activePlan.advanceStep();
    }

    private void executeCraft(ServerLevel level) {
        BoryaInventory inv = this.borya.getBoryaInventory();
        if (tryCraftRecipe(level, inv, Items.OAK_PLANKS, 1, 1, List.of(new ItemStack(Items.OAK_LOG)), "Дубовые доски")
                || tryCraftRecipe(level, inv, Items.STICK, 1, 2,
                List.of(new ItemStack(Items.OAK_PLANKS), new ItemStack(Items.OAK_PLANKS)), "Палки")
                || tryCraftRecipe(level, inv, Items.TORCH, 1, 2,
                List.of(new ItemStack(Items.COAL), new ItemStack(Items.STICK)), "Факелы")
                || tryCraftRecipe(level, inv, Items.BREAD, 3, 1,
                List.of(new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT)), "Хлеб")) {
            this.borya.getSkills().grantXp(SkillBranch.CRAFTING, 15);
            this.borya.getNeeds().onCompletedAutonomousTask();
            this.activePlan.advanceStep();
            return;
        }
        handleStepFailure("недостаточно материалов для крафта");
    }

    private boolean canCraftAnything() {
        if (!this.borya.getSkills().isUnlocked(SkillNode.CRAFT_BASIC_TOOLS)) {
            return false;
        }
        BoryaInventory inv = this.borya.getBoryaInventory();
        return inv.countItem(Items.WHEAT) >= 3
                || (inv.countItem(Items.COAL) >= 1 && inv.countItem(Items.STICK) >= 1)
                || inv.countItem(Items.OAK_LOG) >= 1;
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
            int needed = (int) grid.stream().filter(s -> s.is(req.getItem())).count();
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
            inv.consumeItem(req.getItem(), 1);
        }
        inv.addItem(result);
        this.borya.say(DialogueContext.Situation.CRAFTING_DONE, ruName);
        this.borya.getMemory().addEpisode(level.getGameTime(), "crafting", "Смастерил: " + ruName, this.borya.blockPosition(), 3);
        return true;
    }

    private void executeExplore(WorldSnapshot snap) {
        BlockPos target = snap.boryaPos().offset(
                this.borya.getRandom().nextInt(17) - 8,
                0,
                this.borya.getRandom().nextInt(17) - 8
        );
        BoryaNavigation.MoveStatus st = this.navigation.moveTo(
                target, 0.95D, 4.0D, 2, this.borya.getLearning()
        );
        if (st == BoryaNavigation.MoveStatus.ARRIVED) {
            this.borya.getNeeds().onExploredNewArea();
            this.borya.getSkills().grantXp(SkillBranch.EXPLORATION, 8);
            this.borya.getMemory().rememberLocation("POI", snap.dimensionId(), target, "Разведанное место", 2);
            this.activePlan.advanceStep();
        } else if (st == BoryaNavigation.MoveStatus.STUCK_ABORTED) {
            handleStepFailure("преграда при осмотре");
        }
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
        this.activePlan = null;
    }

    private BlockPos computeSafeRetreatPos(WorldSnapshot snap) {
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

    private static boolean shouldKeepItem(ItemStack stack) {
        return stack.get(DataComponents.FOOD) != null
                || stack.is(ItemTags.PICKAXES)
                || stack.is(ItemTags.SWORDS)
                || stack.is(ItemTags.AXES)
                || stack.is(Items.TORCH);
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
        this.decisionCooldown = 0;
        this.borya.setSleepingOnBed(false);
        stopCuriousInspection();
        this.ticksOnCurrentGoal = BoryaConfig.MIN_GOAL_HOLD_TICKS.get();
    }

    public void resetStuckState() {
        this.navigation.reset();
        this.activePlan = null;
        this.playerRequestedGoal = null;
        this.currentGoal = GoalType.IDLE_OBSERVE;
        this.currentState = BoryaState.IDLE;
        this.borya.setSleepingOnBed(false);
        stopCuriousInspection();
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
