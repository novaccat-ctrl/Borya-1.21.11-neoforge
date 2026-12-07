package com.borya.ai.decision;

public enum GoalType {
    FLEE_DANGER("Уйти от опасности", BoryaState.FLEEING, true),
    DEFEND_OWNER("Защитить владельца", BoryaState.COMBAT, true),
    EAT_FOOD("Перекусить", BoryaState.EATING, false),
    SHARE_FOOD("Поделиться едой с игроком", BoryaState.SHARING_FOOD, false),
    HUNT_FOOD("Добыть себе еду", BoryaState.HUNTING, false),
    RETURN_HOME_AND_REST("Вернуться домой и спать", BoryaState.RETURNING_HOME, false),
    SLEEP_OR_REST("Поспать на кровати", BoryaState.SLEEPING, false),
    FOLLOW_OWNER("Следовать за владельцем", BoryaState.FOLLOWING, false),
    WAIT_AT_POST("Ждать на месте", BoryaState.WAITING, true),
    PICKUP_AND_STORE("Собрать и сложить ресурсы", BoryaState.STORING, false),
    INSPECT_CHEST("Заглянуть в сундук", BoryaState.PEEKING_CHEST, false),
    TEND_FARM("Ухаживать за урожаем", BoryaState.FARMING, false),
    TEND_ANIMALS("Покормить животных", BoryaState.HUSBANDRY, false),
    CHOP_TREE("Нарубить дерева", BoryaState.WOODCUTTING, false),
    MINE_ORE("Добыть руду", BoryaState.MINING, false),
    CRAFT_GEAR("Смастерить предмет", BoryaState.CRAFTING, false),
    EXPLORE_AREA("Исследовать окрестности", BoryaState.EXPLORING, false),
    IDLE_OBSERVE("Наблюдать", BoryaState.IDLE, false);

    private final String ruTitle;
    private final BoryaState state;
    private final boolean critical;

    GoalType(String ruTitle, BoryaState state, boolean critical) {
        this.ruTitle = ruTitle;
        this.state = state;
        this.critical = critical;
    }

    public String getRuTitle() {
        return this.ruTitle;
    }

    public BoryaState getState() {
        return this.state;
    }

    public boolean isCritical() {
        return this.critical;
    }
}
