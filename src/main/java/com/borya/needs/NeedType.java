package com.borya.needs;

public enum NeedType {
    HUNGER("Голод"),
    FATIGUE("Усталость"),
    SAFETY("Безопасность"),
    REST("Отдых"),
    SOCIAL("Общение"),
    EXPLORATION("Исследование"),
    AUTONOMY("Самостоятельность");

    private final String ruTitle;

    NeedType(String ruTitle) {
        this.ruTitle = ruTitle;
    }

    public String getRuTitle() {
        return this.ruTitle;
    }
}
