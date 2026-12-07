package com.borya.dialogue;

import java.util.Locale;

public final class BoryaChatParser {

    public enum ChatIntent {
        NONE,
        WAKE_UP,
        FOLLOW,
        WAIT,
        GO_HOME,
        SLEEP_REST,
        CHOP_WOOD,
        MINE,
        FARM,
        ANIMALS,
        EXPLORE,
        PRAISE,
        ASK_HUNGER,
        ASK_STATUS,
        GREETING,
        SCOLD
    }

    private BoryaChatParser() {
    }

    public static String normalize(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String lower = raw.toLowerCase(Locale.ROOT).replace('ё', 'е').trim();
        if (lower.startsWith("/")) {
            return lower;
        }
        StringBuilder sb = new StringBuilder(lower.length());
        boolean lastSpace = true;
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                sb.append(c);
                lastSpace = false;
            } else if (!lastSpace) {
                sb.append(' ');
                lastSpace = true;
            }
        }
        return sb.toString().trim();
    }

    public static boolean isAddressedToBorya(String normalized) {
        String padded = " " + normalized + " ";
        return normalized.contains("боря")
                || normalized.contains("борь")
                || normalized.contains("борис")
                || normalized.contains("борик")
                || normalized.contains("борян")
                || normalized.contains("котик")
                || normalized.contains("котя")
                || normalized.contains("киса")
                || padded.contains(" кот ")
                || padded.contains(" кота ")
                || padded.contains(" коту ");
    }

    public static ChatIntent parse(String rawText, boolean boryaVeryClose) {
        String norm = normalize(rawText);
        if (norm.isEmpty() || norm.startsWith("/")) {
            return ChatIntent.NONE;
        }
        boolean addressed = isAddressedToBorya(norm);
        ChatIntent intent = detectIntent(norm);
        if (intent == ChatIntent.NONE) {
            return ChatIntent.NONE;
        }
        if (addressed) {
            return intent;
        }
        if (boryaVeryClose && intent != ChatIntent.SCOLD) {
            return intent;
        }
        return ChatIntent.NONE;
    }

    private static ChatIntent detectIntent(String s) {
        if (containsAny(s, "очнись", "вставай", "проснись", "приди в себя")) {
            return ChatIntent.WAKE_UP;
        }
        if (containsAny(s, "иди за мной", "пошли", "пойдем", "ко мне", "за мной", "следуй", "вперед")) {
            return ChatIntent.FOLLOW;
        }
        if (containsAny(s, "стой", "жди", "подожди", "останься", "на месте", "сиди")) {
            return ChatIntent.WAIT;
        }
        if (containsAny(s, "домой", "возвращайся", "к дому")) {
            return ChatIntent.GO_HOME;
        }
        if (containsAny(s, "спать", "отдохни", "отдыхай", "ложись", "поспи", "устал")) {
            if (containsAny(s, "ты устал")) {
                return ChatIntent.ASK_STATUS;
            }
            return ChatIntent.SLEEP_REST;
        }
        if (containsAny(s, "наруби", "дерева", "дерево", "дров", "сруби")) {
            return ChatIntent.CHOP_WOOD;
        }
        if (containsAny(s, "шахт", "руду", "руды", "копай", "уголь", "желез")) {
            return ChatIntent.MINE;
        }
        if (containsAny(s, "урожай", "ферм", "грядк", "огород", "по хозяйств", "собери")) {
            return ChatIntent.FARM;
        }
        if (containsAny(s, "животн", "покорми", "скот", "коров", "овец", "свин", "кур")) {
            return ChatIntent.ANIMALS;
        }
        if (containsAny(s, "исследуй", "поищи", "развед", "осмотрись")) {
            return ChatIntent.EXPLORE;
        }
        if (containsAny(s, "голоден", "кушать", "есть хочешь", "жрать", "поесть", "голод")) {
            return ChatIntent.ASK_HUNGER;
        }
        if (containsAny(s, "как дела", "как ты", "что делаешь", "где ты", "здоровье", "статус", "ты жив")) {
            return ChatIntent.ASK_STATUS;
        }
        if (containsAny(s, "молодец", "хороший", "умница", "красавчик", "лучший", "легенда", "люблю", "спасибо", "милый")) {
            return ChatIntent.PRAISE;
        }
        if (containsAny(s, "привет", "здравствуй", "здарова", "доброе утро", "добрый вечер", "хай")) {
            return ChatIntent.GREETING;
        }
        if (containsAny(s, "плохой", "глупый", "дурак", "отстань", "мешаешь")) {
            return ChatIntent.SCOLD;
        }
        return ChatIntent.NONE;
    }

    private static boolean containsAny(String text, String... needles) {
        for (String n : needles) {
            if (text.contains(n)) {
                return true;
            }
        }
        return false;
    }
}
