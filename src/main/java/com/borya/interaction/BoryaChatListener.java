package com.borya.interaction;

import com.borya.ai.decision.GoalType;
import com.borya.dialogue.BoryaChatParser;
import com.borya.dialogue.BoryaChatParser.ChatIntent;
import com.borya.entity.BoryaEntity;
import com.borya.needs.NeedType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.event.ServerChatEvent;

import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class BoryaChatListener {

    private static final Map<UUID, Long> LAST_PRAISE_TICK = new ConcurrentHashMap<>();

    private BoryaChatListener() {
    }

    public static void onServerChat(ServerChatEvent event) {
        ServerPlayer player = event.getPlayer();
        if (!(player.level() instanceof ServerLevel level) || level.getServer() == null) {
            return;
        }
        String rawText = event.getRawText();

        level.getServer().execute(() -> {
            BoryaEntity borya = level.getEntitiesOfClass(
                            BoryaEntity.class,
                            player.getBoundingBox().inflate(64.0D),
                            b -> b.getOwnerUuid() == null || b.getOwnerUuid().equals(player.getUUID()))
                    .stream()
                    .min(Comparator.comparingDouble(b -> b.distanceToSqr(player)))
                    .orElse(null);

            if (borya == null) {
                return;
            }

            boolean veryClose = borya.distanceToSqr(player) <= 64.0D;
            ChatIntent intent = BoryaChatParser.parse(rawText, veryClose);
            if (intent == ChatIntent.NONE) {
                return;
            }

            if (borya.getOwnerUuid() == null) {
                borya.setOwnerUuid(player.getUUID());
            }

            handleIntent(level, player, borya, intent);
        });
    }

    private static void handleIntent(ServerLevel level, ServerPlayer player, BoryaEntity borya, ChatIntent intent) {
        if (borya.isUnconscious() && intent != ChatIntent.WAKE_UP && intent != ChatIntent.ASK_STATUS) {
            reply(level, player, borya, "Мяу... сил совсем нет. Напиши «Боря, очнись» или /borya ochnis.", SoundEvents.CAT_HURT);
            return;
        }

        switch (intent) {
            case WAKE_UP -> {
                borya.wakeUp();
                reply(level, player, borya, "Фух, пришёл в себя! Спасибо, что позвал.", SoundEvents.CAT_PURR);
            }
            case FOLLOW -> {
                borya.setWaiting(false);
                borya.setFollowing(true);
                borya.getBoryaBrain().requestGoal(GoalType.FOLLOW_OWNER);
                reply(level, player, borya, "Мяу! Уже бегу за тобой!", SoundEvents.CAT_AMBIENT);
            }
            case WAIT -> {
                borya.setWaiting(true);
                borya.setFollowing(false);
                borya.getBoryaBrain().requestGoal(GoalType.WAIT_AT_POST);
                reply(level, player, borya, "Хорошо, сажусь и жду тебя здесь.", SoundEvents.CAT_AMBIENT);
            }
            case GO_HOME -> {
                borya.setWaiting(false);
                String dim = level.dimension().identifier().toString();
                if (borya.getMemory().getHome(dim).isEmpty()) {
                    reply(level, player, borya, "Я ещё не знаю, где наш дом... Посмотри на кровать и нажми R!", SoundEvents.CAT_AMBIENT);
                } else {
                    borya.getBoryaBrain().requestGoal(GoalType.RETURN_HOME_AND_REST);
                    reply(level, player, borya, "Лапы в руки — иду домой!", SoundEvents.CAT_PURR);
                }
            }
            case SLEEP_REST -> {
                borya.setWaiting(false);
                borya.getBoryaBrain().requestGoal(GoalType.SLEEP_OR_REST);
                reply(level, player, borya, "Мрр... ложусь передохнуть.", SoundEvents.CAT_PURR);
            }
            case CHOP_WOOD -> {
                borya.setWaiting(false);
                borya.getBoryaBrain().requestGoal(GoalType.CHOP_TREE);
                reply(level, player, borya, "Иду искать ближайшее дерево, нарублю брёвен!", SoundEvents.CAT_AMBIENT);
            }
            case MINE -> {
                if (!borya.getBoryaInventory().hasPickaxe()) {
                    reply(level, player, borya, "У меня нет кирки в рюкзаке! Подари кирку через ПКМ.", SoundEvents.CAT_BEG_FOR_FOOD);
                } else {
                    borya.setWaiting(false);
                    borya.getBoryaBrain().requestGoal(GoalType.MINE_ORE);
                    reply(level, player, borya, "Кирка наготове, иду за рудой!", SoundEvents.CAT_AMBIENT);
                }
            }
            case FARM -> {
                borya.setWaiting(false);
                borya.getBoryaBrain().requestGoal(GoalType.TEND_FARM);
                reply(level, player, borya, "Пошёл проверять спелый урожай на грядках!", SoundEvents.CAT_AMBIENT);
            }
            case ANIMALS -> {
                if (!borya.getBoryaInventory().hasAnimalFeed()) {
                    reply(level, player, borya, "В рюкзаке нет корма для животных (пшеницы/моркови).", SoundEvents.CAT_BEG_FOR_FOOD);
                } else {
                    borya.setWaiting(false);
                    borya.getBoryaBrain().requestGoal(GoalType.TEND_ANIMALS);
                    reply(level, player, borya, "Бегу кормить зверюшек!", SoundEvents.CAT_PURR);
                }
            }
            case EXPLORE -> {
                borya.setWaiting(false);
                borya.getBoryaBrain().requestGoal(GoalType.EXPLORE_AREA);
                reply(level, player, borya, "Осмотрюсь вокруг — вдруг найду что-нибудь интересное!", SoundEvents.CAT_AMBIENT);
            }
            case ASK_HUNGER -> {
                int hunger = (int) Math.round(borya.getNeeds().get(NeedType.HUNGER));
                if (hunger >= 75) {
                    reply(level, player, borya, "Я сытый (" + hunger + "%), но от рыбки никогда не откажусь!", SoundEvents.CAT_PURR);
                } else if (hunger >= 40) {
                    reply(level, player, borya, "Слегка проголодался (" + hunger + "%). Перекусил бы!", SoundEvents.CAT_BEG_FOR_FOOD);
                } else {
                    reply(level, player, borya, "Очень голодный (" + hunger + "%)! Дай что-нибудь вкусное!", SoundEvents.CAT_BEG_FOR_FOOD);
                }
            }
            case ASK_STATUS -> {
                int hunger = (int) Math.round(borya.getNeeds().get(NeedType.HUNGER));
                int energy = (int) Math.round(100.0D - borya.getNeeds().get(NeedType.FATIGUE));
                String msg = String.format(
                        "У меня всё %s! Занятие: %s | HP: %.0f/%.0f | Сытость: %d%% | Бодрость: %d%% | Дружба: %s.",
                        borya.getHealth() > 12 ? "хорошо" : "так себе",
                        borya.getBoryaBrain().getCurrentState().getRuTitle(),
                        borya.getHealth(),
                        borya.getMaxHealth(),
                        hunger,
                        energy,
                        borya.getRelationships().getTier().getRuTitle()
                );
                reply(level, player, borya, msg, SoundEvents.CAT_AMBIENT);
            }
            case PRAISE -> {
                long now = level.getGameTime();
                long prev = LAST_PRAISE_TICK.getOrDefault(borya.getUUID(), -1000L);
                if (now - prev >= 200L) {
                    LAST_PRAISE_TICK.put(borya.getUUID(), now);
                    borya.getRelationships().onAdventureTogether();
                    borya.getNeeds().onSocialInteraction();
                    borya.setMoodCode(1);
                }
                reply(level, player, borya, "Мурр-мяу! Приятно стараться для такого друга!", SoundEvents.CAT_PURR);
            }
            case GREETING -> {
                borya.getNeeds().onSocialInteraction();
                reply(level, player, borya, "Привет! Я рядом и готов к приключениям.", SoundEvents.CAT_PURR);
            }
            case SCOLD -> {
                borya.setMoodCode(3);
                reply(level, player, borya, "Фрр... ладно, не ворчи, я стараюсь как могу.", SoundEvents.CAT_HISS);
            }
            case NONE -> {
            }
        }
    }

    private static void reply(ServerLevel level, ServerPlayer player, BoryaEntity borya, String text, SoundEvent sound) {
        level.playSound(null, borya.getX(), borya.getY(), borya.getZ(), sound, borya.getSoundSource(), 0.8F, 1.05F);
        player.displayClientMessage(Component.literal("§b[Боря]§r " + text), false);
        player.displayClientMessage(Component.literal("§e" + text), true);
    }
}
