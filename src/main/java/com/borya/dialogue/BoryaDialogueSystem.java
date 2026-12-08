package com.borya.dialogue;

import com.borya.relationships.RelationshipTier;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public final class BoryaDialogueSystem {

    public record DialogueResult(String key, String arg, String fallbackRu) {
    }

    private static final int RECENT_HISTORY_LIMIT = 24;
    private final Deque<String> recentLines = new ArrayDeque<>();
    private final Random random = new Random();
    private String lastLine = "";

    public String generateLine(DialogueContext ctx) {
        return generateLineWithKey(ctx).fallbackRu();
    }

    public DialogueResult generateLineWithKey(DialogueContext ctx) {
        List<DialogueResult> candidates = buildCandidates(ctx);
        if (candidates.isEmpty()) {
            return new DialogueResult("dialogue.borya.default", "", "Мрр... смотрю по сторонам.");
        }
        List<DialogueResult> fresh = new ArrayList<>();
        for (DialogueResult item : candidates) {
            if (!this.recentLines.contains(item.fallbackRu()) && !item.fallbackRu().equals(this.lastLine)) {
                fresh.add(item);
            }
        }
        if (fresh.isEmpty()) {
            for (DialogueResult item : candidates) {
                if (!item.fallbackRu().equals(this.lastLine)) {
                    fresh.add(item);
                }
            }
        }
        List<DialogueResult> pool = fresh.isEmpty() ? candidates : fresh;
        DialogueResult chosen = pool.get(this.random.nextInt(pool.size()));
        this.lastLine = chosen.fallbackRu();
        if (this.recentLines.size() >= RECENT_HISTORY_LIMIT) {
            this.recentLines.removeFirst();
        }
        this.recentLines.addLast(chosen.fallbackRu());
        return chosen;
    }

    private List<DialogueResult> buildCandidates(DialogueContext ctx) {
        List<DialogueResult> list = new ArrayList<>();
        boolean friendly = ctx.tier().ordinal() >= RelationshipTier.COMPANION.ordinal();

        switch (ctx.situation()) {
            case FIRST_MEETING -> {
                list.add(new DialogueResult("dialogue.borya.first_meeting.0", "", "Мяу! Я твой пушистый спутник. Можешь писать мне в чат или нажать R!"));
                list.add(new DialogueResult("dialogue.borya.first_meeting.1", "", "Привет! Буду бегать рядом и помогать. Нажми R для команд!"));
            }
            case RETURNING_HOME -> {
                if (ctx.isNight()) {
                    list.add(new DialogueResult("dialogue.borya.returning_home.night", "", "Стемнело, бегу домой к тёплой кровати."));
                } else {
                    list.add(new DialogueResult("dialogue.borya.returning_home.day", "", "Пора домой — проверю сундуки и отдохну."));
                }
                if (friendly) {
                    list.add(new DialogueResult("dialogue.borya.returning_home.friendly", "", "Дома и стены греют, особенно вместе с тобой."));
                }
            }
            case JOURNEY_START -> {
                list.add(new DialogueResult("dialogue.borya.journey_start.0", "", "Выдвигаемся! Ушки на макушке, не отстану."));
                if (friendly) {
                    list.add(new DialogueResult("dialogue.borya.journey_start.1", "", "С тобой хоть на край света. Веди!"));
                }
            }
            case DANGER_SPOTTED -> {
                list.add(new DialogueResult("dialogue.borya.danger_spotted.0", "", "Фрр! Враги рядом, будь осторожен!"));
                list.add(new DialogueResult("dialogue.borya.danger_spotted.1", "", "Слышу монстров поблизости — лапы наготове!"));
            }
            case GIFT_RECEIVED -> {
                if (friendly) {
                    list.add(new DialogueResult("dialogue.borya.gift_received.friendly", "", "Мурр, спасибо! Как раз то, что нужно!"));
                } else {
                    list.add(new DialogueResult("dialogue.borya.gift_received.0", "", "Спасибо за подарок, убрал в рюкзак."));
                }
                list.add(new DialogueResult("dialogue.borya.gift_received.1", "", "Ого, полезная штука! Спасибо!"));
            }
            case TASK_FAILED -> {
                String reason = ctx.detail() == null || ctx.detail().isEmpty() ? "путь перекрыт" : ctx.detail();
                list.add(new DialogueResult("dialogue.borya.task_failed.0", reason, "Не могу пролезть (" + reason + "), займусь другим."));
                list.add(new DialogueResult("dialogue.borya.task_failed.1", reason, "Здесь не пройти (" + reason + "). Ищу другое дело."));
            }
            case MINING_TOGETHER -> {
                list.add(new DialogueResult("dialogue.borya.mining_together.0", "", "Вижу руду — сейчас откопаю!"));
                list.add(new DialogueResult("dialogue.borya.mining_together.1", "", "Кирка звенит — добываю руду."));
            }
            case RESTING -> {
                if (ctx.isNight()) {
                    list.add(new DialogueResult("dialogue.borya.resting.night", "", "Глаза слипаются... сворачиваюсь на кровати."));
                } else {
                    list.add(new DialogueResult("dialogue.borya.resting.day", "", "Прилягу немного передохнуть."));
                }
                list.add(new DialogueResult("dialogue.borya.resting.1", "", "Мрр... нужно набраться сил."));
            }
            case NIGHT_FALL -> {
                list.add(new DialogueResult("dialogue.borya.night_fall.0", "", "Солнце садится! Пора поближе к свету и кровати."));
                list.add(new DialogueResult("dialogue.borya.night_fall.1", "", "Ночь наступает, ушки настороже."));
            }
            case FARMING_DONE -> list.add(new DialogueResult("dialogue.borya.farming_done", "", "Урожай на грядках собран, всё аккуратно!"));
            case CRAFTING_DONE -> {
                String det = ctx.detail() == null ? "" : ctx.detail();
                list.add(new DialogueResult("dialogue.borya.crafting_done", det, "Лапками смастерил: " + det + "."));
            }
            case HUNGRY_COMPLAINT -> {
                list.add(new DialogueResult("dialogue.borya.hungry_complaint.0", "", "Живот урчит... нет ли чего-нибудь вкусного?"));
                list.add(new DialogueResult("dialogue.borya.hungry_complaint.1", "", "Проголодался я! Пойду загляну в сундук или поищу еду."));
            }
            case WALLED_IN_WARNING -> list.add(new DialogueResult("dialogue.borya.walled_in_warning", "", "Эй, зачем ты меня замуровал?! Открой проход!"));
            case WALLED_IN_LEAVE -> list.add(new DialogueResult("dialogue.borya.walled_in_leave", "", "Так с друзьями не поступают... Я ухожу сам по себе."));
            case EXHAUSTED -> list.add(new DialogueResult("dialogue.borya.exhausted", "", "Лапки не держат... падаю без сил (/borya ochnis)."));
            case WOKE_UP -> list.add(new DialogueResult("dialogue.borya.woke_up", "", "Фух, очнулся! Спасибо, что помог."));
            case WILDLIFE_SPOTTED -> {
                String animal = ctx.detail() == null ? "" : ctx.detail();
                switch (animal) {
                    case "cow" -> list.add(new DialogueResult("dialogue.borya.wildlife.cow", "", "Корова! Задумчивая такая... но молоко вкусное."));
                    case "chicken" -> list.add(new DialogueResult("dialogue.borya.wildlife.chicken", "", "Курица! Опять кудахчет под лапами."));
                    case "sheep" -> list.add(new DialogueResult("dialogue.borya.wildlife.sheep", "", "Овечка пушистая, почти как я!"));
                    case "pig" -> list.add(new DialogueResult("dialogue.borya.wildlife.pig", "", "Хрюшка бегает. Может, покормим её?"));
                    case "horse" -> list.add(new DialogueResult("dialogue.borya.wildlife.horse", "", "Лошадь! Держаться от её копыт подальше..."));
                    default -> list.add(new DialogueResult("dialogue.borya.wildlife.other", "", "Какой интересный зверёк рядом."));
                }
            }
            case BEE_PANIC -> {
                list.add(new DialogueResult("dialogue.borya.bee_panic.0", "", "ААА, ПЧЕЛА! Убери её от моего носа!"));
                list.add(new DialogueResult("dialogue.borya.bee_panic.1", "", "Жужжит! Не люблю пчёл, отхожу подальше!"));
            }
            case OCELOT_SPOTTED -> {
                list.add(new DialogueResult("dialogue.borya.ocelot.0", "", "Ого, оцелот! Дальний родственник в кустах!"));
                list.add(new DialogueResult("dialogue.borya.ocelot.1", "", "Смотри, кошачий сородич пробежал!"));
            }
            case WATER_COMPLAINT -> {
                list.add(new DialogueResult("dialogue.borya.water.0", "", "Брр, лапы промокли! Ненавижу воду..."));
                list.add(new DialogueResult("dialogue.borya.water.1", "", "Мокрая шерсть — это ужасно, вылезаю скорее!"));
            }
            case RAIN_COMPLAINT -> {
                list.add(new DialogueResult("dialogue.borya.rain.0", "", "Дождь пошёл! Шерсть намокнет, ищу крышу."));
                list.add(new DialogueResult("dialogue.borya.rain.1", "", "Сыро сверху льёт, пойдём под навес."));
            }
            case PLAYER_STARING -> {
                list.add(new DialogueResult("dialogue.borya.staring.0", "", "Мяу? У меня что-то на носу осталось?"));
                list.add(new DialogueResult("dialogue.borya.staring.1", "", "Чего ты на меня так пристально смотришь?"));
            }
            case PLAYER_EATING -> {
                list.add(new DialogueResult("dialogue.borya.eating.0", "", "Вкусно пахнет... поделишься кусочком?"));
                list.add(new DialogueResult("dialogue.borya.eating.1", "", "Хрустишь прямо рядом с голодным котом!"));
            }
            case HOUSE_PROGRESS -> {
                String pct = ctx.detail() == null ? "0" : ctx.detail();
                list.add(new DialogueResult("dialogue.borya.house_progress", pct, "Наш дом становится уютнее (" + pct + "% готово)!"));
            }
            case CHOPPING_WOOD -> {
                list.add(new DialogueResult("dialogue.borya.chopping.0", "", "Помогаю рубить дерево — брёвна пригодятся!"));
                list.add(new DialogueResult("dialogue.borya.chopping.1", "", "Держи мою долю брёвен, я постарался!"));
            }
            case CHEST_TOOK_FOOD -> list.add(new DialogueResult("dialogue.borya.chest_food", "", "Взял немного припасов из сундука — рюкзак был пуст."));
            case TNT_PANIC -> list.add(new DialogueResult("dialogue.borya.tnt_panic", "", "ШИПИТ ДИНАМИТ! БЕГИИИИИ!"));
            case CURIOUS_INSPECT -> {
                String what = ctx.detail() == null ? "" : ctx.detail();
                switch (what) {
                    case "flower" -> {
                        list.add(new DialogueResult("dialogue.borya.curious.flower.0", "", "Ой, цветочек! Пахнет вкусно..."));
                        list.add(new DialogueResult("dialogue.borya.curious.flower.1", "", "Мрр, какая красивая травинка!"));
                    }
                    case "crouch" -> {
                        list.add(new DialogueResult("dialogue.borya.curious.crouch.0", "", "Что мы там под ногами разглядываем?"));
                        list.add(new DialogueResult("dialogue.borya.curious.crouch.1", "", "Мяу? Ты что-то уронил в траву?"));
                    }
                    case "ore" -> {
                        list.add(new DialogueResult("dialogue.borya.curious.ore.0", "", "Смотри, там в камне что-то блестит!"));
                        list.add(new DialogueResult("dialogue.borya.curious.ore.1", "", "Интересная жила... потрогать бы лапкой."));
                    }
                    case "workbench" -> list.add(new DialogueResult("dialogue.borya.curious.workbench", "", "Хм... чего бы такого на верстаке смастерить?"));
                    case "animal" -> list.add(new DialogueResult("dialogue.borya.curious.animal", "", "Привет, зверушка! Познакомимся?"));
                    default -> {
                        list.add(new DialogueResult("dialogue.borya.curious.0", "", "Хм... любопытная штуковина!"));
                        list.add(new DialogueResult("dialogue.borya.curious.1", "", "Ого, дай-ка поближе рассмотрю!"));
                    }
                }
            }
            case INSPECT_CHEST -> {
                String detail = ctx.detail() == null ? "" : ctx.detail();
                if ("empty".equals(detail)) {
                    list.add(new DialogueResult("dialogue.borya.chest.empty.0", "", "Заглянул в сундук — а там пустовато..."));
                    list.add(new DialogueResult("dialogue.borya.chest.empty.1", "", "Проверил сундук. Надо бы его пополнить!"));
                } else if ("took_tool".equals(detail)) {
                    list.add(new DialogueResult("dialogue.borya.chest.tool", "", "О! Нашёл инструмент в сундуке, беру себе!"));
                } else {
                    list.add(new DialogueResult("dialogue.borya.chest.full.0", "", "Мрр, сколько добра у тебя в сундуке!"));
                    list.add(new DialogueResult("dialogue.borya.chest.full.1", "", "Открыл сундук, проверил запасы — всё на месте."));
                }
            }
            case BORED_CHAT -> {
                boolean underground = "underground".equals(ctx.detail());
                if (underground) {
                    list.add(new DialogueResult("dialogue.borya.bored.ug.0", "", "Эхо в пещере слышно... мяяу!"));
                    list.add(new DialogueResult("dialogue.borya.bored.ug.1", "", "Тут прохладно под землёй, держусь рядом с факелом."));
                    list.add(new DialogueResult("dialogue.borya.bored.ug.2", "", "Лапки в каменной пыли — зато интересно!"));
                    list.add(new DialogueResult("dialogue.borya.bored.ug.3", "", "Прислушиваюсь: кажется, где-то рядом течёт лава или вода..."));
                } else {
                    list.add(new DialogueResult("dialogue.borya.bored.surf.0", "", "Мрр... побегаю немного вокруг, осмотрюсь."));
                    list.add(new DialogueResult("dialogue.borya.bored.surf.1", "", "Солнышко, ветерок — красота!"));
                    list.add(new DialogueResult("dialogue.borya.bored.surf.2", "", "Интересно, что вон за тем холмом?"));
                    list.add(new DialogueResult("dialogue.borya.bored.surf.3", "", "Мяу! Почешешь котика за ушком?"));
                    list.add(new DialogueResult("dialogue.borya.bored.surf.4", "", "Слышу шорох в траве — наверное, букашка пробежала."));
                    if (friendly) {
                        list.add(new DialogueResult("dialogue.borya.bored.surf.5", "", "Мне просто нравится ходить рядом с тобой."));
                    }
                }
            }
            case OPEN_DOOR_FUN -> list.add(new DialogueResult("dialogue.borya.open_door", "", "Сам дверь открыл — лапами умею!"));
            case BED_BROKEN -> {
                list.add(new DialogueResult("dialogue.borya.bed_broken.0", "", "Кровать пропала... Это знак. Плохой."));
                list.add(new DialogueResult("dialogue.borya.bed_broken.1", "", "Эй! Ты зачем мою кровать сломал?!"));
            }
            case SPECIAL_GIFT -> {
                String kind = ctx.detail() == null ? "" : ctx.detail();
                switch (kind) {
                    case "totem" -> {
                        list.add(new DialogueResult("dialogue.borya.special.totem.0", "", "Какой странный золотой тотем... и красивый. Спасибо!"));
                        list.add(new DialogueResult("dialogue.borya.special.totem.1", "", "Ого, тотем! С ним мне спокойнее, спасибо!"));
                    }
                    case "fish" -> {
                        list.add(new DialogueResult("dialogue.borya.special.fish.0", "", "РЫБКА! Мурр, ты лучший, спасибо!"));
                        list.add(new DialogueResult("dialogue.borya.special.fish.1", "", "Свежая рыбка! Обожаю тебя!"));
                    }
                    case "gem" -> list.add(new DialogueResult("dialogue.borya.special.gem", "", "Блестит как мои глаза! Уберу в рюкзак, спасибо!"));
                    case "gold_apple" -> list.add(new DialogueResult("dialogue.borya.special.gold_apple", "", "Золотое яблочко! Спасибо, буду беречь!"));
                    default -> list.add(new DialogueResult("dialogue.borya.special.default", "", "Спасибо за подарок!"));
                }
            }
            case TOTEM_SAVED -> list.add(new DialogueResult("dialogue.borya.totem_saved", "", "МЯУ!! Тотем сработал — я чуть не погиб!"));
            case LIGHTNING_FRIGHT -> {
                list.add(new DialogueResult("dialogue.borya.lightning.0", "", "МЯУ!! МОЛНИЯ!! У меня вся шерсть дыбом!"));
                list.add(new DialogueResult("dialogue.borya.lightning.1", "", "ГРОМ!! Спрячусь за тебя, мне страшно!"));
            }
            case PORTAL_GOODBYE -> {
                list.add(new DialogueResult("dialogue.borya.portal_bye.0", "", "Жалко, что я не могу пойти с тобой в портал... Не задерживайся!"));
                list.add(new DialogueResult("dialogue.borya.portal_bye.1", "", "Буду ждать тебя прямо здесь у портала, ладно?"));
            }
            case PET_MEET_FRIEND -> {
                String friendName = ctx.detail() == null || ctx.detail().isEmpty() ? "хвостик" : ctx.detail();
                list.add(new DialogueResult("dialogue.borya.pet_meet.0", friendName, "Ой, привет! Давай дружить, " + friendName + "!"));
                list.add(new DialogueResult("dialogue.borya.pet_meet.1", friendName, "Мурр! Приятно познакомиться, сосед!"));
            }
            case PET_PLAY_TAG -> {
                list.add(new DialogueResult("dialogue.borya.pet_tag.0", "", "Догоняй, если сможешь! Мяу!"));
                list.add(new DialogueResult("dialogue.borya.pet_tag.1", "", "Чур я бегаю быстрее! Погнали в догонялки!"));
            }
            case PET_PLAY_HIDE -> {
                list.add(new DialogueResult("dialogue.borya.pet_hide.0", "", "Считаю до пяти... раз, два, три — прячься!"));
                list.add(new DialogueResult("dialogue.borya.pet_hide.1", "", "Тсс, я спрятался! Попробуй найди меня!"));
            }
            case PET_PLAY_DANCE -> {
                list.add(new DialogueResult("dialogue.borya.pet_dance.0", "", "Танцуем вместе! Ля-ля-мурр!"));
                list.add(new DialogueResult("dialogue.borya.pet_dance.1", "", "Смотри, как мы круто прыгаем под ритм!"));
            }
            case PORTAL_WELCOME_BACK -> {
                list.add(new DialogueResult("dialogue.borya.portal_back.0", "", "УРА!! Ты вернулся! Я так скучал без тебя!"));
                list.add(new DialogueResult("dialogue.borya.portal_back.1", "", "Мурр-мяу! Наконец-то ты дома, дай потрусь о ногу!"));
            }
            case OWNER_DROPPED_ITEM -> {
                list.add(new DialogueResult("dialogue.borya.dropped_item.0", "", "Ой, ты что-то выронил! Сейчас подберу и поберегу!"));
                list.add(new DialogueResult("dialogue.borya.dropped_item.1", "", "Смотри, упало! Можно мне понюхать?"));
            }
            case LONG_ABSENCE_GREETING -> {
                list.add(new DialogueResult("dialogue.borya.long_absence.0", "", "Где ты так долго пропадал?! Я все ушки проглядел!"));
                list.add(new DialogueResult("dialogue.borya.long_absence.1", "", "Мяу! Наконец-то ты вернулся к своему котику!"));
            }
            case BURROW_HIDE -> {
                list.add(new DialogueResult("dialogue.borya.burrow.0", "", "Ой-ой, крипер/паук!! Я в ямке, прогони его!"));
                list.add(new DialogueResult("dialogue.borya.burrow.1", "", "Не вылезу из норки, пока там страшно!"));
            }
            case SHARED_FOOD_WITH_OWNER -> {
                list.add(new DialogueResult("dialogue.borya.share_food.0", "", "Ты проголодался? Держи перекусить, я делюсь!"));
                list.add(new DialogueResult("dialogue.borya.share_food.1", "", "Мурр, возьми еду из моего рюкзака — нам обоим нужны силы!"));
            }
            case HUNTED_FOR_FOOD -> {
                list.add(new DialogueResult("dialogue.borya.hunted_food.0", "", "Сам добыл себе поесть — охотник из меня что надо!"));
                list.add(new DialogueResult("dialogue.borya.hunted_food.1", "", "Живот урчал, пришлось поохотиться на обед."));
            }
        }
        return list;
    }

    public int getRecentHistorySize() {
        return this.recentLines.size();
    }
}
