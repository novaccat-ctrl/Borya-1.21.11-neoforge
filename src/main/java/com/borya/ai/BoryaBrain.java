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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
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
    private boolean lastKnownNight;

    public BoryaBrain(BoryaEntity borya) {
        this.borya = borya;
        this.navigation = new BoryaNavigation(borya);
    }

    public void serverTick(ServerLevel level) {
        if (this.borya.isUnconscious()) {
            this.currentState = BoryaState.UNCONSCIOUS;
            this.navigation.reset();
            return;
        }

        long t0 = System.nanoTime();
        WorldSnapshot snap = this.perception.getOrRefresh(this.borya, level, false);
        this.diagnostics.recordPerceptionTimeNs(System.nanoTime() - t0);

        if (this.borya.tickCount % 20 == 0) {
            boolean activeWork = this.currentState == BoryaState.MINING
                    || this.currentState == BoryaState.FARMING
                    || this.currentState == BoryaState.COMBAT
                    || this.currentState == BoryaState.EXPLORING;
            boolean resting = this.currentState == BoryaState.RESTING || this.currentState == BoryaState.SLEEPING;

            this.borya.getNeeds().updateSecond(
                    activeWork,
                    snap.isNight(),
                    resting,
                    snap.ownerPresent() && snap.distanceToOwner() <= 10.0D,
                    snap.hostileCount() > 0,
                    snap.nearHome(),
                    snap.healthRatio()
            );

            if (snap.isNight() && !this.lastKnownNight) {
                this.borya.say(DialogueContext.Situation.NIGHT_FALL, "");
                if (snap.ownerPresent() && snap.nearHome()) {
                    this.borya.getLearning().observePlayerAtHomeAtNight(true);
                }
            }
            this.lastKnownNight = snap.isNight();

            if (this.borya.getNeeds().get(NeedType.HUNGER) < 22.0D && !snap.hasFoodInInventory()
                    && this.borya.tickCount % 400 == 0) {
                this.borya.say(DialogueContext.Situation.HUNGRY_COMPLAINT, "");
            }

            if (this.borya.getNeeds().isExhausted()) {
                this.borya.enterUnconsciousState();
                return;
            }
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
        executeCurrentPlan(level, snap);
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
                if (chosen == GoalType.RETURN_HOME_AND_REST) {
                    this.borya.say(DialogueContext.Situation.RETURNING_HOME, "");
                } else if (chosen == GoalType.FLEE_DANGER) {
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
                        this.currentGoal == GoalType.FLEE_DANGER ? 1.28D : 1.05D,
                        6.25D,
                        BoryaConfig.MAX_PLAN_RETRIES.get(),
                        this.borya.getLearning()
                );
                if (status == BoryaNavigation.MoveStatus.ARRIVED) {
                    this.activePlan.advanceStep();
                } else if (status == BoryaNavigation.MoveStatus.STUCK_ABORTED) {
                    handleStepFailure("не удалось пройти к цели");
                }
            }
            case FLEE_FROM_DANGER -> {
                BlockPos fleeTarget = computeSafeRetreatPos(snap);
                BoryaNavigation.MoveStatus status = this.navigation.moveTo(
                        fleeTarget, 1.30D, 4.0D, 2, this.borya.getLearning()
                );
                if (status == BoryaNavigation.MoveStatus.ARRIVED || snap.hostileCount() == 0) {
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
                    target.blockPosition(), 1.20D, 4.5D, BoryaConfig.MAX_PLAN_RETRIES.get(), this.borya.getLearning()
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
                SoundEvents.GENERIC_EAT, this.borya.getSoundSource(), 0.7F, 1.0F);
        this.borya.getMemory().addEpisode(level.getGameTime(), "needs", "Подкрепился", this.borya.blockPosition(), 1);
        this.activePlan.advanceStep();
    }

    private void executeRest(WorldSnapshot snap) {
        this.navigation.reset();
        this.currentState = snap.isNight() ? BoryaState.SLEEPING : BoryaState.RESTING;
        if (this.borya.tickCount % 20 == 0) {
            this.borya.getNeeds().add(NeedType.FATIGUE, -6.0D);
            this.borya.getNeeds().add(NeedType.REST, +6.5D);
            if (this.borya.getSkills().isUnlocked(SkillNode.FRIEND_QUICK_RECOVERY)) {
                this.borya.heal(1.0F);
            }
        }
        if (this.borya.getNeeds().get(NeedType.FATIGUE) <= 15.0D && !snap.isNight()) {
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
        BlockEntity be = level.getBlockEntity(chestPos);
        if (!(be instanceof Container chest)) {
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
            handleStepFailure("нет подходящего корма для животного");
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
        this.ticksOnCurrentGoal = BoryaConfig.MIN_GOAL_HOLD_TICKS.get();
    }

    public void resetStuckState() {
        this.navigation.reset();
        this.activePlan = null;
        this.playerRequestedGoal = null;
        this.currentGoal = GoalType.IDLE_OBSERVE;
        this.currentState = BoryaState.IDLE;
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
}
