package com.borya.ai.decision;

public enum BoryaState {
    IDLE("Осмотр"),
    FOLLOWING("Следует за игроком"),
    WAITING("Ждёт на месте"),
    RETURNING_HOME("Возвращается домой"),
    RESTING("Отдыхает"),
    SLEEPING("Спит на кровати"),
    EATING("Ест"),
    HUNTING("Добывает еду"),
    SHARING_FOOD("Делится едой"),
    FLEEING("Убегает от опасности"),
    COMBAT("Защищается"),
    FARMING("Занимается огородом"),
    HUSBANDRY("Ухаживает за животными"),
    MINING("Добывает руду"),
    WOODCUTTING("Рубит дерево"),
    CRAFTING("Мастерит"),
    EXPLORING("Любопытно гуляет"),
    STORING("Убирает вещи в сундук"),
    PEEKING_CHEST("Заглядывает в сундук"),
    UNCONSCIOUS("Без сил");

    private final String ruTitle;

    BoryaState(String ruTitle) {
        this.ruTitle = ruTitle;
    }

    public String getRuTitle() {
        return this.ruTitle;
    }
}
