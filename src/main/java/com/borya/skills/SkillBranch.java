package com.borya.skills;

public enum SkillBranch {
    MINING("Шахтёрство"),
    CRAFTING("Ремесло"),
    HUSBANDRY("Животноводство"),
    FARMING("Садоводство"),
    EXPLORATION("Исследование"),
    FRIENDSHIP("Дружба");

    private final String ruTitle;

    SkillBranch(String ruTitle) {
        this.ruTitle = ruTitle;
    }

    public String getRuTitle() {
        return this.ruTitle;
    }
}
