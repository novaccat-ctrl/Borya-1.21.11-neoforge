package com.borya.dialogue;

import com.borya.relationships.RelationshipTier;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public final class BoryaDialogueSystem {

    private static final int RECENT_HISTORY_LIMIT = 24;
    private final Deque<String> recentLines = new ArrayDeque<>();
    private final Random random = new Random();
    private String lastLine = "";

    public String generateLine(DialogueContext ctx) {
        List<String> candidates = buildCandidates(ctx);
        if (candidates.isEmpty()) {
            return "Мрр... смотрю по сторонам.";
        }
        List<String> fresh = new ArrayList<>();
        for (String line : candidates) {
            if (!this.recentLines.contains(line) && !line.equals(this.lastLine)) {
                fresh.add(line);
            }
        }
        if (fresh.isEmpty()) {
            for (String line : candidates) {
                if (!line.equals(this.lastLine)) {
                    fresh.add(line);
                }
            }
        }
        List<String> pool = fresh.isEmpty() ? candidates : fresh;
        String chosen = pool.get(this.random.nextInt(pool.size()));
        this.lastLine = chosen;
        if (this.recentLines.size() >= RECENT_HISTORY_LIMIT) {
            this.recentLines.removeFirst();
        }
        this.recentLines.addLast(chosen);
        return chosen;
    }

    private List<String> buildCandidates(DialogueContext ctx) {
        List<String> list = new ArrayList<>();
        boolean friendly = ctx.tier().ordinal() >= RelationshipTier.COMPANION.ordinal();

        switch (ctx.situation()) {
            case FIRST_MEETING -> {
                list.add("Мяу! Я Боря, твой пушистый спутник. Можешь писать мне в чат или нажать R!");
                list.add("Привет! Я Боря — буду бегать рядом и помогать. Нажми R для команд!");
            }
            case RETURNING_HOME -> {
                list.add(ctx.isNight() ? "Стемнело, бегу домой к тёплой кровати." : "Пора домой — проверю сундуки и отдохну.");
                if (friendly) list.add("Дома и стены греют, особенно вместе с тобой.");
            }
            case JOURNEY_START -> {
                list.add("Выдвигаемся! Ушки на макушке, не отстану.");
                if (friendly) list.add("С тобой хоть на край света. Веди!");
            }
            case DANGER_SPOTTED -> {
                list.add("Фрр! Враги рядом, будь осторожен!");
                list.add("Слышу монстров поблизости — лапы наготове!");
            }
            case GIFT_RECEIVED -> {
                list.add(friendly ? "Мурр, спасибо! Как раз то, что нужно!" : "Спасибо за подарок, убрал в рюкзак.");
                list.add("Ого, полезная штука! Спасибо!");
            }
            case TASK_FAILED -> {
                String reason = ctx.detail() == null || ctx.detail().isEmpty() ? "путь перекрыт" : ctx.detail();
                list.add("Не могу пролезть (" + reason + "), займусь другим.");
                list.add("Здесь не пройти (" + reason + "). Ищу другое дело.");
            }
            case MINING_TOGETHER -> {
                list.add("Вижу руду — сейчас откопаю!");
                list.add("Кирка звенит — добываю руду.");
            }
            case RESTING -> {
                list.add(ctx.isNight() ? "Глаза слипаются... сворачиваюсь на кровати." : "Прилягу немного передохнуть.");
                list.add("Мрр... нужно набраться сил.");
            }
            case NIGHT_FALL -> {
                list.add("Солнце садится! Пора поближе к свету и кровати.");
                list.add("Ночь наступает, ушки настороже.");
            }
            case FARMING_DONE -> list.add("Урожай на грядках собран, всё аккуратно!");
            case CRAFTING_DONE -> list.add("Лапками смастерил: " + ctx.detail() + ".");
            case HUNGRY_COMPLAINT -> {
                list.add("Живот урчит... нет ли чего-нибудь вкусного?");
                list.add("Проголодался я! Пойду загляну в сундук или поищу еду.");
            }
            case WALLED_IN_WARNING -> list.add("Эй, зачем ты меня замуровал?! Открой проход!");
            case WALLED_IN_LEAVE -> list.add("Так с друзьями не поступают... Я ухожу сам по себе.");
            case EXHAUSTED -> list.add("Лапки не держат... падаю без сил (/borya ochnis).");
            case WOKE_UP -> list.add("Фух, очнулся! Спасибо, что помог.");
            case WILDLIFE_SPOTTED -> {
                String animal = ctx.detail() == null ? "" : ctx.detail();
                switch (animal) {
                    case "cow" -> list.add("Корова! Задумчивая такая... но молоко вкусное.");
                    case "chicken" -> list.add("Курица! Опять кудахчет под лапами.");
                    case "sheep" -> list.add("Овечка пушистая, почти как я!");
                    case "pig" -> list.add("Хрюшка бегает. Может, покормим её?");
                    case "horse" -> list.add("Лошадь! Держаться от её копыт подальше...");
                    default -> list.add("Какой интересный зверёк рядом.");
                }
            }
            case BEE_PANIC -> {
                list.add("ААА, ПЧЕЛА! Убери её от моего носа!");
                list.add("Жужжит! Не люблю пчёл, отхожу подальше!");
            }
            case OCELOT_SPOTTED -> {
                list.add("Ого, оцелот! Дальний родственник в кустах!");
                list.add("Смотри, кошачий сородич пробежал!");
            }
            case WATER_COMPLAINT -> {
                list.add("Брр, лапы промокли! Ненавижу воду...");
                list.add("Мокрая шерсть — это ужасно, вылезаю скорее!");
            }
            case RAIN_COMPLAINT -> {
                list.add("Дождь пошёл! Шерсть намокнет, ищу крышу.");
                list.add("Сыро сверху льёт, пойдём под навес.");
            }
            case PLAYER_STARING -> {
                list.add("Мяу? У меня что-то на носу осталось?");
                list.add("Чего ты на меня так пристально смотришь?");
            }
            case PLAYER_EATING -> {
                list.add("Вкусно пахнет... поделишься кусочком?");
                list.add("Хрустишь прямо рядом с голодным котом!");
            }
            case HOUSE_PROGRESS -> list.add("Наш дом становится уютнее (" + ctx.detail() + "% готово)!");
            case CHOPPING_WOOD -> {
                list.add("Помогаю рубить дерево — брёвна пригодятся!");
                list.add("Держи мою долю брёвен, я постарался!");
            }
            case CHEST_TOOK_FOOD -> list.add("Взял немного припасов из сундука — рюкзак был пуст.");
            case TNT_PANIC -> list.add("ШИПИТ ДИНАМИТ! БЕГИИИИИ!");
            case CURIOUS_INSPECT -> {
                String what = ctx.detail() == null ? "" : ctx.detail();
                switch (what) {
                    case "flower" -> {
                        list.add("Ой, цветочек! Пахнет вкусно...");
                        list.add("Мрр, какая красивая травинка!");
                    }
                    case "crouch" -> {
                        list.add("Что мы там под ногами разглядываем?");
                        list.add("Мяу? Ты что-то уронил в траву?");
                    }
                    case "ore" -> {
                        list.add("Смотри, там в камне что-то блестит!");
                        list.add("Интересная жила... потрогать бы лапкой.");
                    }
                    case "workbench" -> list.add("Хм... чего бы такого на верстаке смастерить?");
                    case "animal" -> list.add("Привет, зверушка! Познакомимся?");
                    default -> {
                        list.add("Хм... любопытная штуковина!");
                        list.add("Ого, дай-ка поближе рассмотрю!");
                    }
                }
            }
            case INSPECT_CHEST -> {
                String detail = ctx.detail() == null ? "" : ctx.detail();
                if ("empty".equals(detail)) {
                    list.add("Заглянул в сундук — а там пустовато...");
                    list.add("Проверил сундук. Надо бы его пополнить!");
                } else if ("took_tool".equals(detail)) {
                    list.add("О! Нашёл инструмент в сундуке, беру себе!");
                } else {
                    list.add("Мрр, сколько добра у тебя в сундуке!");
                    list.add("Открыл сундук, проверил запасы — всё на месте.");
                }
            }
            case BORED_CHAT -> {
                boolean underground = "underground".equals(ctx.detail());
                if (underground) {
                    list.add("Эхо в пещере слышно... мяяу!");
                    list.add("Тут прохладно под землёй, держусь рядом с факелом.");
                    list.add("Лапки в каменной пыли — зато интересно!");
                    list.add("Прислушиваюсь: кажется, где-то рядом течёт лава или вода...");
                } else {
                    list.add("Мрр... побегаю немного вокруг, осмотрюсь.");
                    list.add("Солнышко, ветерок — красота!");
                    list.add("Интересно, что вон за тем холмом?");
                    list.add("Мяу! Почешешь котика за ушком?");
                    list.add("Слышу шорох в траве — наверное, букашка пробежала.");
                    if (friendly) {
                        list.add("Мне просто нравится ходить рядом с тобой.");
                    }
                }
            }
            case OPEN_DOOR_FUN -> list.add("Сам дверь открыл — лапами умею!");
            case BED_BROKEN -> {
                list.add("Кровать пропала... Это знак. Плохой.");
                list.add("Эй! Ты зачем мою кровать сломал?!");
            }
            case SPECIAL_GIFT -> {
                String kind = ctx.detail() == null ? "" : ctx.detail();
                switch (kind) {
                    case "totem" -> {
                        list.add("Какой странный золотой тотем... и красивый. Спасибо!");
                        list.add("Ого, тотем! С ним мне спокойнее, спасибо!");
                    }
                    case "fish" -> {
                        list.add("РЫБКА! Мурр, ты лучший, спасибо!");
                        list.add("Свежая рыбка! Обожаю тебя!");
                    }
                    case "gem" -> list.add("Блестит как мои глаза! Уберу в рюкзак, спасибо!");
                    case "gold_apple" -> list.add("Золотое яблочко! Спасибо, буду беречь!");
                    default -> list.add("Спасибо за подарок!");
                }
            }
            case TOTEM_SAVED -> list.add("МЯУ!! Тотем сработал — я чуть не погиб!");
            case LIGHTNING_FRIGHT -> {
                list.add("МЯУ!! МОЛНИЯ!! У меня вся шерсть дыбом!");
                list.add("ГРОМ!! Спрячусь за тебя, мне страшно!");
            }
            case PORTAL_GOODBYE -> {
                list.add("Жалко, что я не могу пойти с тобой в портал... Не задерживайся!");
                list.add("Буду ждать тебя прямо здесь у портала, ладно?");
            }
            case PORTAL_WELCOME_BACK -> {
                list.add("УРА!! Ты вернулся! Я так скучал без тебя!");
                list.add("Мурр-мяу! Наконец-то ты дома, дай потрусь о ногу!");
            }
            case OWNER_DROPPED_ITEM -> {
                list.add("Ой, ты что-то выронил! Сейчас подберу и поберегу!");
                list.add("Смотри, упало! Можно мне понюхать?");
            }
            case LONG_ABSENCE_GREETING -> {
                list.add("Где ты так долго пропадал?! Я все ушки проглядел!");
                list.add("Мяу! Наконец-то ты вернулся к своему котику!");
            }
            case BURROW_HIDE -> {
                list.add("Ой-ой, крипер/паук!! Я в ямке, прогони его!");
                list.add("Не вылезу из норки, пока там страшно!");
            }
            case SHARED_FOOD_WITH_OWNER -> {
                list.add("Ты проголодался? Держи перекусить, я делюсь!");
                list.add("Мурр, возьми еду из моего рюкзака — нам обоим нужны силы!");
            }
            case HUNTED_FOR_FOOD -> {
                list.add("Сам добыл себе поесть — охотник из меня что надо!");
                list.add("Живот урчал, пришлось поохотиться на обед.");
            }
        }
        return list;
    }

    public int getRecentHistorySize() {
        return this.recentLines.size();
    }
}
