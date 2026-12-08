package com.borya.entity;

import com.borya.ai.BoryaBrain;
import com.borya.ai.goals.BoryaAutonomousGoal;
import com.borya.dialogue.BoryaDialogueSystem;
import com.borya.dialogue.DialogueContext;
import com.borya.inventory.BoryaInventory;
import com.borya.memory.BoryaLearning;
import com.borya.memory.BoryaMemory;
import com.borya.memory.BoryaWorldMemory;
import com.borya.needs.BoryaNeeds;
import com.borya.needs.NeedType;
import com.borya.relationships.BoryaRelationships;
import com.borya.skills.BoryaSkills;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public class BoryaEntity extends PathfinderMob {

    private static final EntityDataAccessor<Boolean> DATA_FOLLOWING =
            SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WAITING =
            SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_UNCONSCIOUS =
            SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SLEEPING_ON_BED =
            SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CURIOUS_CROUCH =
            SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SITTING_POSE =
            SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HAPPY_JUMP =
            SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_MOOD =
            SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_HEAD_TILT =
            SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_EYE_LOOK_X =
            SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_EYE_LOOK_Y =
            SynchedEntityData.defineId(BoryaEntity.class, EntityDataSerializers.FLOAT);

    private static final String TAG_FOLLOWING = "borya_following";
    private static final String TAG_WAITING = "borya_waiting";
    private static final String TAG_UNCONSCIOUS = "borya_unconscious";
    private static final String TAG_OWNER = "borya_owner";

    private final BoryaNeeds needs = new BoryaNeeds();
    private final BoryaMemory memory = new BoryaMemory();
    private final BoryaLearning learning = new BoryaLearning();
    private final BoryaRelationships relationships = new BoryaRelationships();
    private final BoryaSkills skills = new BoryaSkills();
    private final BoryaInventory boryaInventory = new BoryaInventory();
    private final BoryaDialogueSystem dialogueSystem = new BoryaDialogueSystem();
    private final BoryaBrain brain = new BoryaBrain(this);

    @Nullable
    private UUID ownerUuid;
    private String lastDialogue = "";
    private long lastDialogueTick = -200L;

    public BoryaEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
        this.setPersistenceRequired();
        if (this.getNavigation() instanceof GroundPathNavigation groundNav) {
            groundNav.setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.STEP_HEIGHT, 1.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FOLLOWING, true);
        builder.define(DATA_WAITING, false);
        builder.define(DATA_UNCONSCIOUS, false);
        builder.define(DATA_SLEEPING_ON_BED, false);
        builder.define(DATA_CURIOUS_CROUCH, false);
        builder.define(DATA_SITTING_POSE, false);
        builder.define(DATA_HAPPY_JUMP, false);
        builder.define(DATA_MOOD, 0);
        builder.define(DATA_HEAD_TILT, 0.0F);
        builder.define(DATA_EYE_LOOK_X, 0.0F);
        builder.define(DATA_EYE_LOOK_Y, 0.0F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new BoryaAutonomousGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        if (this.ownerUuid == null) {
            this.ownerUuid = player.getUUID();
            this.setFollowing(true);
            this.setWaiting(false);
            player.displayClientMessage(Component.translatable("message.borya.bound_owner"), true);
            this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.CAT_PURR, getSoundSource(), 0.8F, 1.1F);
            return InteractionResult.CONSUME;
        }

        if (!this.ownerUuid.equals(player.getUUID())) {
            player.displayClientMessage(Component.translatable("message.borya.not_owner"), true);
            this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.CAT_HISS, getSoundSource(), 0.6F, 1.0F);
            return InteractionResult.CONSUME;
        }

        if (player.isCrouching() && player instanceof ServerPlayer serverPlayer) {
            openBackpackMenu(serverPlayer);
            return InteractionResult.CONSUME;
        }

        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty()) {
            ItemStack gift = held.copyWithCount(1);
            ItemStack rem = this.boryaInventory.addItem(gift);
            if (rem.isEmpty()) {
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                FoodProperties food = gift.get(DataComponents.FOOD);
                boolean favorite = false;
                if (food != null) {
                    String itemId = BuiltInRegistries.ITEM.getKey(gift.getItem()).toString();
                    favorite = this.learning.getFoodPreference(itemId) > 1.25D;
                    this.learning.reinforceFoodGift(itemId);
                }
                this.relationships.onGiftReceived(favorite);
                this.needs.onSocialInteraction();
                // Показываем подарок прямо в лапке Бори
                ItemStack prevHand = this.getMainHandItem().copy();
                if (this.boryaInventory.consumeItem(gift.getItem(), 1)) {
                    this.setItemSlot(EquipmentSlot.MAINHAND, gift.copy());
                    if (!prevHand.isEmpty()) {
                        this.boryaInventory.addItem(prevHand);
                    }
                } else {
                    this.equipBestGearFromInventory();
                }
                this.triggerHappyJump();
                this.memory.addEpisode(this.level().getGameTime(), "social",
                        "Получил подарок: " + gift.getHoverName().getString(), this.blockPosition(), 3);
                String specialKind = classifySpecialGift(gift);
                if (specialKind != null) {
                    say(DialogueContext.Situation.SPECIAL_GIFT, specialKind);
                } else {
                    say(DialogueContext.Situation.GIFT_RECEIVED, gift.getHoverName().getString());
                }
                this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.CAT_PURR, getSoundSource(), 0.85F, 1.15F);
                return InteractionResult.CONSUME;
            }
        }

        boolean nextWait = !this.isWaiting();
        this.setWaiting(nextWait);
        this.setFollowing(!nextWait);
        this.brain.resetStuckState();

        player.displayClientMessage(Component.translatable(
                nextWait ? "message.borya.follow_off" : "message.borya.follow_on"
        ), true);
        this.level().playSound(null, getX(), getY(), getZ(), SoundEvents.CAT_AMBIENT, getSoundSource(), 0.75F, nextWait ? 0.9F : 1.15F);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource damageSource, float amount) {
        if (this.isUnconscious() && !damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        if (this.getHealth() - amount <= 0.0F && !damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (tryUseTotemOfUndying(level)) {
                return false;
            }
        }
        boolean damaged = super.hurtServer(level, damageSource, amount);
        if (damaged && this.isAlive()) {
            this.learning.recordDangerAt(this.blockPosition());
            this.needs.add(NeedType.SAFETY, -25.0D);
            this.setSleepingOnBed(false);
            this.setCuriousCrouching(false);
            this.setMoodCode(2);
            if (damageSource.getEntity() instanceof Player attacker && attacker.getUUID().equals(this.ownerUuid)) {
                this.relationships.onFriendlyFireOrHarm();
                spawnMoodParticles(level, ParticleTypes.ANGRY_VILLAGER, 4);
            }
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.CAT_HURT, getSoundSource(), 0.85F, 1.0F);
            this.memory.addEpisode(level.getGameTime(), "danger",
                    "Получен урон (" + String.format("%.1f", amount) + ")", this.blockPosition(), 4);
            if (this.getHealth() <= 3.0F && !this.isUnconscious()) {
                enterUnconsciousState();
            }
        }
        return damaged;
    }

    @Override
    public void die(DamageSource damageSource) {
        super.die(damageSource);
        if (this.level() instanceof ServerLevel serverLevel && this.ownerUuid != null) {
            BoryaWorldMemory wm = BoryaWorldMemory.get(serverLevel);
            int prevLives = wm.getOwnerBackup(this.ownerUuid)
                    .map(BoryaWorldMemory.OwnerBackup::livesUsed)
                    .orElse(0);
            long reviveAt = serverLevel.getServer().overworld().getGameTime() + 200L;
            wm.saveOwnerBackup(this.ownerUuid, this, true, prevLives + 1, reviveAt);
            Player owner = getOwner();
            if (owner != null) {
                owner.displayClientMessage(Component.literal(
                        "§c[Боря]§r Мяу!.. Я погиб, но у котов много жизней — вернусь через 10 сек (или /borya revive)!"
                ), false);
            }
        }
    }

    public void restoreFromBackup(BoryaWorldMemory.OwnerBackup backup) {
        this.memory.copyFrom(backup.memory());
        this.learning.copyFrom(backup.learning());
        this.relationships.copyFrom(backup.relationships());
        this.skills.copyFrom(backup.skills());
        this.boryaInventory.clearContent();
        for (ItemStack item : backup.inventoryItems()) {
            this.boryaInventory.addItem(item);
        }
        this.equipBestGearFromInventory();
        this.setHealth(this.getMaxHealth());
        this.setUnconscious(false);
        this.setSleepingOnBed(false);
    }

    private boolean tryUseTotemOfUndying(ServerLevel level) {
        boolean consumed = false;
        if (this.getMainHandItem().is(Items.TOTEM_OF_UNDYING)) {
            this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            consumed = true;
        } else if (this.boryaInventory.consumeItem(Items.TOTEM_OF_UNDYING, 1)) {
            consumed = true;
        }
        if (!consumed) {
            return false;
        }
        this.setHealth(6.0F);
        this.removeAllEffects();
        this.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1));
        this.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY() + 1.0D, getZ(), 28, 0.4D, 0.6D, 0.4D, 0.25D);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.TOTEM_USE, getSoundSource(), 1.0F, 1.0F);
        this.setMoodCode(2);
        say(DialogueContext.Situation.TOTEM_SAVED, "");
        return true;
    }

    @Nullable
    private static String classifySpecialGift(ItemStack stack) {
        if (stack.is(Items.TOTEM_OF_UNDYING)) return "totem";
        if (stack.is(Items.COD) || stack.is(Items.SALMON) || stack.is(Items.COOKED_COD)
                || stack.is(Items.COOKED_SALMON) || stack.is(Items.TROPICAL_FISH)) return "fish";
        if (stack.is(Items.DIAMOND) || stack.is(Items.EMERALD)) return "gem";
        if (stack.is(Items.GOLDEN_APPLE) || stack.is(Items.ENCHANTED_GOLDEN_APPLE)) return "gold_apple";
        return null;
    }

    public void spawnMoodParticles(ServerLevel level, SimpleParticleType particle, int count) {
        level.sendParticles(particle, getX(), getY() + 1.9D, getZ(), count, 0.28D, 0.2D, 0.28D, 0.02D);
    }

    public void onBedBroken(ServerLevel level, Player breaker) {
        this.memory.forgetBed();
        this.setSleepingOnBed(false);
        this.brain.resetStuckState();
        this.setMoodCode(3);
        this.relationships.onFriendlyFireOrHarm();
        this.getLookControl().setLookAt(breaker, 30.0F, 30.0F);
        spawnMoodParticles(level, ParticleTypes.ANGRY_VILLAGER, 6);
        say(DialogueContext.Situation.BED_BROKEN, "");
    }

    public void enterUnconsciousState() {
        this.setUnconscious(true);
        this.setSleepingOnBed(false);
        this.setCuriousCrouching(false);
        this.brain.resetStuckState();
        say(DialogueContext.Situation.EXHAUSTED, "");
    }

    public void wakeUp() {
        this.setUnconscious(false);
        this.needs.set(NeedType.FATIGUE, 30.0D);
        this.needs.set(NeedType.REST, 65.0D);
        this.setHealth(Math.max(this.getHealth(), 8.0F));
        this.relationships.onHelpedPlayerOrRevived();
        this.setMoodCode(1);
        say(DialogueContext.Situation.WOKE_UP, "");
    }

    public void say(DialogueContext.Situation situation, String detail) {
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }
        long now = serverLevel.getGameTime();
        boolean urgent = situation == DialogueContext.Situation.FIRST_MEETING
                || situation == DialogueContext.Situation.WALLED_IN_LEAVE
                || situation == DialogueContext.Situation.EXHAUSTED
                || situation == DialogueContext.Situation.TNT_PANIC
                || situation == DialogueContext.Situation.BEE_PANIC;
        if (!urgent && now - this.lastDialogueTick < 45L) {
            return;
        }
        var snap = this.brain.getPerception().getCached();
        DialogueContext ctx = new DialogueContext(
                situation,
                this.brain.getCurrentState(),
                snap.isNight(),
                snap.isRaining(),
                snap.biomeId(),
                this.relationships.getTier(),
                detail
        );
        String line = this.dialogueSystem.generateLine(ctx);
        this.lastDialogue = line;
        this.lastDialogueTick = now;

        SoundEvent catSound = pickCatSound(situation);
        serverLevel.playSound(null, getX(), getY(), getZ(), catSound, getSoundSource(), 0.72F, 0.95F + this.random.nextFloat() * 0.25F);

        Player owner = getOwner();
        if (owner != null && owner.level() == serverLevel && owner.distanceToSqr(this) <= 2500.0D) {
            owner.displayClientMessage(Component.literal("§e" + line), true);
            boolean chatEcho = urgent
                    || situation == DialogueContext.Situation.CHEST_TOOK_FOOD
                    || situation == DialogueContext.Situation.HOUSE_PROGRESS
                    || situation == DialogueContext.Situation.BED_BROKEN
                    || situation == DialogueContext.Situation.SPECIAL_GIFT
                    || situation == DialogueContext.Situation.TOTEM_SAVED
                    || situation == DialogueContext.Situation.PORTAL_WELCOME_BACK
                    || situation == DialogueContext.Situation.LONG_ABSENCE_GREETING;
            if (chatEcho) {
                owner.displayClientMessage(Component.literal("§b[Боря]§r " + line), false);
            }
        }
    }

    private static SoundEvent pickCatSound(DialogueContext.Situation situation) {
        return switch (situation) {
            case GIFT_RECEIVED, RESTING, FIRST_MEETING, HOUSE_PROGRESS -> SoundEvents.CAT_PURR;
            case DANGER_SPOTTED, BEE_PANIC, TNT_PANIC, WALLED_IN_WARNING, WALLED_IN_LEAVE -> SoundEvents.CAT_HISS;
            case PLAYER_EATING, HUNGRY_COMPLAINT -> SoundEvents.CAT_BEG_FOR_FOOD;
            default -> SoundEvents.CAT_AMBIENT;
        };
    }

    public void openBackpackMenu(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
                (id, playerInv, p) -> new ChestMenu(MenuType.GENERIC_9x2, id, playerInv, this.boryaInventory, 2),
                Component.literal("Рюкзак Бори")
        ));
    }

    public void equipBestGearFromInventory() {
        int bestSlot = findBestToolSlot(s -> s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES), Blocks.COBWEB.defaultBlockState());
        if (bestSlot >= 0 && this.getMainHandItem().isEmpty()) {
            ItemStack taken = this.boryaInventory.removeItem(bestSlot, 1);
            this.setItemSlot(EquipmentSlot.MAINHAND, taken);
        }
        if (this.getOffhandItem().isEmpty()) {
            int shieldSlot = this.boryaInventory.findFirstSlot(s -> s.is(Items.SHIELD));
            if (shieldSlot >= 0) {
                ItemStack shield = this.boryaInventory.removeItem(shieldSlot, 1);
                this.setItemSlot(EquipmentSlot.OFFHAND, shield);
            }
        }
    }

    public boolean equipBowFromInventory() {
        if (this.getMainHandItem().is(Items.BOW)) {
            return true;
        }
        int bowSlot = this.boryaInventory.findFirstSlot(s -> s.is(Items.BOW));
        if (bowSlot < 0) {
            return false;
        }
        ItemStack currentCopy = this.getMainHandItem().copy();
        ItemStack bow = this.boryaInventory.removeItem(bowSlot, 1);
        this.setItemSlot(EquipmentSlot.MAINHAND, bow);
        if (!currentCopy.isEmpty()) {
            this.boryaInventory.addItem(currentCopy);
        }
        return true;
    }

    public void equipMeleeFromInventory() {
        int bestSlot = findBestToolSlot(s -> s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES), Blocks.COBWEB.defaultBlockState());
        if (bestSlot < 0) {
            return;
        }
        ItemStack current = this.getMainHandItem();
        if (current.is(ItemTags.SWORDS) || current.is(ItemTags.AXES)) {
            return;
        }
        ItemStack currentCopy = current.copy();
        ItemStack weapon = this.boryaInventory.removeItem(bestSlot, 1);
        this.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        if (!currentCopy.isEmpty()) {
            this.boryaInventory.addItem(currentCopy);
        }
    }

    public void equipPickaxeFromInventory() {
        int bestSlot = findBestToolSlot(s -> s.is(ItemTags.PICKAXES), Blocks.IRON_ORE.defaultBlockState());
        if (bestSlot < 0) return;
        ItemStack best = this.boryaInventory.getItem(bestSlot);
        ItemStack current = this.getMainHandItem();
        if (current.is(ItemTags.PICKAXES) && current.getDestroySpeed(Blocks.IRON_ORE.defaultBlockState())
                >= best.getDestroySpeed(Blocks.IRON_ORE.defaultBlockState())) {
            return;
        }
        ItemStack currentCopy = current.copy();
        ItemStack pick = this.boryaInventory.removeItem(bestSlot, 1);
        this.setItemSlot(EquipmentSlot.MAINHAND, pick);
        if (!currentCopy.isEmpty()) {
            this.boryaInventory.addItem(currentCopy);
        }
    }

    public void equipAxeFromInventory() {
        int bestSlot = findBestToolSlot(s -> s.is(ItemTags.AXES), Blocks.OAK_LOG.defaultBlockState());
        if (bestSlot < 0) return;
        ItemStack best = this.boryaInventory.getItem(bestSlot);
        ItemStack current = this.getMainHandItem();
        if (current.is(ItemTags.AXES) && current.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState())
                >= best.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState())) {
            return;
        }
        ItemStack currentCopy = current.copy();
        ItemStack axe = this.boryaInventory.removeItem(bestSlot, 1);
        this.setItemSlot(EquipmentSlot.MAINHAND, axe);
        if (!currentCopy.isEmpty()) {
            this.boryaInventory.addItem(currentCopy);
        }
    }

    private int findBestToolSlot(java.util.function.Predicate<ItemStack> pred, net.minecraft.world.level.block.state.BlockState sample) {
        int best = -1;
        float bestSpeed = -1.0F;
        for (int i = 0; i < this.boryaInventory.getContainerSize(); i++) {
            ItemStack s = this.boryaInventory.getItem(i);
            if (!s.isEmpty() && pred.test(s)) {
                float sp = s.getDestroySpeed(sample);
                if (sp > bestSpeed) {
                    bestSpeed = sp;
                    best = i;
                }
            }
        }
        return best;
    }

    public void markBedLocation(BlockPos pos) {
        if (this.level() instanceof ServerLevel serverLevel) {
            String dim = serverLevel.dimension().identifier().toString();
            this.memory.rememberLocation("BED", dim, pos, "Кровать Бори", 15);
            this.memory.rememberLocation("HOME", dim, pos, "Дом Бори", 15);
            this.relationships.onHomeEstablished();
            this.memory.addEpisode(serverLevel.getGameTime(), "home", "Запомнил свою кровать и дом", pos, 4);
            BoryaWorldMemory.get(serverLevel).saveArchive(this.getUUID(), this.memory, this.learning, serverLevel.getGameTime());
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setFollowing(input.getBooleanOr(TAG_FOLLOWING, true));
        this.setWaiting(input.getBooleanOr(TAG_WAITING, false));
        this.setUnconscious(input.getBooleanOr(TAG_UNCONSCIOUS, false));

        String rawOwner = input.getStringOr(TAG_OWNER, "");
        if (!rawOwner.isEmpty()) {
            try {
                this.ownerUuid = UUID.fromString(rawOwner);
            } catch (IllegalArgumentException ignored) {
                this.ownerUuid = null;
            }
        } else {
            this.ownerUuid = null;
        }

        this.needs.load(input);
        this.memory.load(input);
        this.learning.load(input);
        this.relationships.load(input);
        this.skills.load(input);
        this.boryaInventory.load(input);

        if (this.level() instanceof ServerLevel serverLevel && this.memory.getEpisodicCount() == 0) {
            var archive = BoryaWorldMemory.get(serverLevel).getArchive(this.getUUID());
            if (archive != null) {
                archive.memory().getRecentEpisodes(10).forEach(e ->
                        this.memory.addEpisode(e.gameTime(), e.category(), e.summary(), new BlockPos(e.x(), e.y(), e.z()), e.importance()));
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean(TAG_FOLLOWING, this.isFollowing());
        output.putBoolean(TAG_WAITING, this.isWaiting());
        output.putBoolean(TAG_UNCONSCIOUS, this.isUnconscious());
        if (this.ownerUuid != null) {
            output.putString(TAG_OWNER, this.ownerUuid.toString());
        }

        this.needs.save(output);
        this.memory.save(output);
        this.learning.save(output);
        this.relationships.save(output);
        this.skills.save(output);
        this.boryaInventory.save(output);

        if (this.level() instanceof ServerLevel serverLevel) {
            BoryaWorldMemory.get(serverLevel).saveArchive(this.getUUID(), this.memory, this.learning, serverLevel.getGameTime());
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    public boolean isFollowing() {
        return this.entityData.get(DATA_FOLLOWING);
    }

    public void setFollowing(boolean following) {
        this.entityData.set(DATA_FOLLOWING, following);
    }

    public boolean isWaiting() {
        return this.entityData.get(DATA_WAITING);
    }

    public void setWaiting(boolean waiting) {
        this.entityData.set(DATA_WAITING, waiting);
    }

    public boolean isUnconscious() {
        return this.entityData.get(DATA_UNCONSCIOUS);
    }

    public void setUnconscious(boolean unconscious) {
        this.entityData.set(DATA_UNCONSCIOUS, unconscious);
    }

    public boolean isSleepingOnBed() {
        return this.entityData.get(DATA_SLEEPING_ON_BED);
    }

    public void setSleepingOnBed(boolean sleeping) {
        this.entityData.set(DATA_SLEEPING_ON_BED, sleeping);
    }

    public boolean isSittingPose() {
        return this.entityData.get(DATA_SITTING_POSE);
    }

    public void setSittingPose(boolean sitting) {
        this.entityData.set(DATA_SITTING_POSE, sitting);
    }

    public boolean isHappyJumping() {
        return this.entityData.get(DATA_HAPPY_JUMP);
    }

    public void setHappyJumping(boolean happy) {
        this.entityData.set(DATA_HAPPY_JUMP, happy);
    }

    public void triggerHappyJump() {
        this.setMoodCode(1);
        this.setSittingPose(false);
        this.setHappyJumping(true);
        this.brain.startHappyJump();
        if (this.level() instanceof ServerLevel sl) {
            spawnMoodParticles(sl, ParticleTypes.HEART, 6);
        }
    }

    public boolean isCuriousCrouching() {
        return this.entityData.get(DATA_CURIOUS_CROUCH);
    }

    public void setCuriousCrouching(boolean crouching) {
        this.entityData.set(DATA_CURIOUS_CROUCH, crouching);
        this.setShiftKeyDown(crouching);
    }

    public int getMoodCode() {
        return this.entityData.get(DATA_MOOD);
    }

    public void setMoodCode(int mood) {
        this.entityData.set(DATA_MOOD, mood);
    }

    public float getHeadTilt() {
        return this.entityData.get(DATA_HEAD_TILT);
    }

    public void setHeadTilt(float tilt) {
        this.entityData.set(DATA_HEAD_TILT, tilt);
    }

    public float getEyeLookX() {
        return this.entityData.get(DATA_EYE_LOOK_X);
    }

    public float getEyeLookY() {
        return this.entityData.get(DATA_EYE_LOOK_Y);
    }

    public void setEyeLook(float x, float y) {
        this.entityData.set(DATA_EYE_LOOK_X, x);
        this.entityData.set(DATA_EYE_LOOK_Y, y);
    }

    @Nullable
    public UUID getOwnerUuid() {
        return this.ownerUuid;
    }

    public void setOwnerUuid(@Nullable UUID ownerUuid) {
        this.ownerUuid = ownerUuid;
    }

    @Nullable
    public Player getOwner() {
        if (this.ownerUuid == null) {
            return null;
        }
        if (this.level() instanceof ServerLevel serverLevel) {
            return serverLevel.getPlayerByUUID(this.ownerUuid);
        }
        return this.level().getPlayerByUUID(this.ownerUuid);
    }

    public BoryaNeeds getNeeds() {
        return this.needs;
    }

    public BoryaMemory getMemory() {
        return this.memory;
    }

    public BoryaLearning getLearning() {
        return this.learning;
    }

    public BoryaRelationships getRelationships() {
        return this.relationships;
    }

    public BoryaSkills getSkills() {
        return this.skills;
    }

    public BoryaInventory getBoryaInventory() {
        return this.boryaInventory;
    }

    public BoryaBrain getBoryaBrain() {
        return this.brain;
    }

    public String getLastDialogue() {
        return this.lastDialogue;
    }
}
