package com.borya.dialogue;

import com.borya.relationships.RelationshipTier;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;

public final class BoryaDialogueSystem {

    private static final int RECENT_HISTORY_LIMIT = 6;
    private final Deque<String> recentLines = new ArrayDeque<>();
    private final Random random = new Random();

    public String generateLine(DialogueContext ctx) {
        List<String> candidates = buildCandidates(ctx);
        if (candidates.isEmpty()) {
            return "Держусь рядом и смотрю по сторонам.";
        }

        List<String> fresh = new ArrayList<>();
        for (String line : candidates) {
            if (!this.recentLines.contains(line)) {
                fresh.add(line);
            }
        }
        List<String> pool = fresh.isEmpty() ? candidates : fresh;
        String chosen = pool.get(this.random.nextInt(pool.size()));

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
                list.add("Привет! Я Боря. Будем осваиваться вместе — нажми H для профиля или R для команд.");
                list.add("Здравствуй, путник! Я Боря, буду жить неподалёку и помогать в делах.");
            }
            case RETURNING_HOME -> {
                list.add(ctx.isNight()
                        ? "Стемнело, пора возвращаться к дому и отдохнуть."
                        : "Возвращаюсь к нашему дому — проверю запасы и переведу дух.");
                if (friendly) {
                    list.add("Дома всегда спокойнее, особенно когда знаешь, куда возвращаться.");
                }
                if (ctx.isRaining()) {
                    list.add("Сыро на улице, спрячусь-ка под крышу.");
                }
            }
            case JOURNEY_START -> {
                list.add("Выдвигаемся! Слежу за дорогой, не отстану.");
                if (!ctx.biomeName().isEmpty()) {
                    list.add("Интересные края (" + ctx.biomeName() + "). Пошли осмотримся!");
                }
                if (friendly) {
                    list.add("С тобой хоть на край карты. Веди!");
                }
            }
            case DANGER_SPOTTED -> {
                list.add("Осторожно, рядом неспокойно! Прикрою или отойду в сторону.");
                list.add("Слышу врагов поблизости — держусь настороже!");
                if (ctx.detail() != null && !ctx.detail().isEmpty()) {
                    list.add("Опасность рядом: " + ctx.detail() + "!");
                }
            }
            case GIFT_RECEIVED -> {
                list.add(friendly
                        ? "Спасибо! Ты всегда знаешь, что пригодится в дороге."
                        : "Спасибо за подарок, убрал в рюкзак.");
                list.add("О, отличная вещь! Обязательно применю с пользой.");
            }
            case TASK_FAILED -> {
                String reason = ctx.detail() == null || ctx.detail().isEmpty() ? "путь перекрыт" : ctx.detail();
                list.add("Не могу пройти к цели (" + reason + "). Меняю задачу.");
                list.add("Здесь застреваю (" + reason + "), попробую заняться другим делом.");
            }
            case MINING_TOGETHER -> {
                list.add("Вижу жилу руды неподалёку, сейчас добуду.");
                list.add("Кирка готова — разрабатываю руду впереди.");
            }
            case RESTING -> {
                list.add(ctx.isNight()
                        ? "Ночь на дворе — самое время выспаться и набраться сил."
                        : "Присяду передохнуть, ноги гудят после беготни.");
                list.add("Немного восстановлю силы и снова в строй.");
            }
            case NIGHT_FALL -> {
                list.add("Солнце садится. Нам лучше держаться ближе к свету и кроватям.");
                list.add("Наступает ночь — вылезут мобы, будь начеку.");
            }
            case FARMING_DONE -> {
                list.add("Собрал спелый урожай на грядках, порядок.");
                list.add("Грядки ухожены — часть плодов у себя в рюкзаке.");
            }
            case CRAFTING_DONE -> {
                list.add("Смастерил полезную вещь на верстаке: " + ctx.detail() + ".");
                list.add("Руки помнят ремесло — готово: " + ctx.detail() + ".");
            }
            case HUNGRY_COMPLAINT -> {
                list.add("Живот урчит... Пойду поищу что-нибудь перекусить.");
                list.add("Проголодался я. Если есть лишний кусок — не откажусь!");
            }
            case WALLED_IN_WARNING -> list.add("Эй, ты зачем меня замуровал?! Открой проход, мне так не по себе.");
            case WALLED_IN_LEAVE -> list.add("Так дела не делаются... Я ухожу и пока останусь сам по себе.");
            case EXHAUSTED -> list.add("Сил совсем не осталось... Нужно передохнуть (или напиши /borya ochnis).");
            case WOKE_UP -> list.add("Фух, пришёл в себя! Спасибо, что не бросил.");
        }
        return list;
    }

    public int getRecentHistorySize() {
        return this.recentLines.size();
    }
}
