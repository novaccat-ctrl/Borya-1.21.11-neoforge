package com.borya.skills;

public enum SkillNode {
    MINE_DARKNESS_SIGHT("mine_sight", SkillBranch.MINING, 1, "Смелость под землёй", "Не боится спускаться в шахты и ищет открытую руду."),
    MINE_EXTRA_DROP("mine_extra", SkillBranch.MINING, 2, "Аккуратная кирка", "Имеет шанс добыть дополнительный ресурс при добыче руды."),
    CRAFT_BASIC_TOOLS("craft_tools", SkillBranch.CRAFTING, 1, "Базовое ремесло", "Крафтит доски, палки, факелы, хлеб, верстак и деревянные инструменты."),
    CRAFT_ARMOR_REPAIR("craft_gear", SkillBranch.CRAFTING, 2, "Мастер инструментов", "Крафтит каменные и железные кирки/топоры/мечи, щит и печку из своих ресурсов."),
    HUSBANDRY_FEEDING("husbandry_feed", SkillBranch.HUSBANDRY, 1, "Уход за скотом", "Кормит ближайших животных подходящим кормом из инвентаря."),
    HUSBANDRY_BREEDING("husbandry_breed", SkillBranch.HUSBANDRY, 2, "Разведение", "Приводит сытых животных в состояние размножения."),
    FARMING_HARVEST("farm_harvest", SkillBranch.FARMING, 1, "Сбор урожая", "Собирает созревшие культуры и подбирает выпавшие плоды."),
    FARMING_REPLANT("farm_replant", SkillBranch.FARMING, 2, "Заботливый пахарь", "Сразу досаживает семена на грядку после сбора урожая."),
    EXPLORE_PATHFINDER("explore_path", SkillBranch.EXPLORATION, 1, "Следопыт", "Расширяет радиус поиска ресурсов и запоминает интересные места."),
    EXPLORE_DANGER_SENSE("explore_sense", SkillBranch.EXPLORATION, 2, "Чутьё путника", "Раньше замечает угрозы и быстрее уходит из опасных зон."),
    FRIEND_COMBAT_SUPPORT("friend_combat", SkillBranch.FRIENDSHIP, 1, "Заступник", "Готов защищать владельца от враждебных мобов при наличии оружия."),
    FRIEND_QUICK_RECOVERY("friend_heal", SkillBranch.FRIENDSHIP, 2, "Верное плечо", "Быстрее восстанавливает силы рядом с домом и игроком.");

    private final String id;
    private final SkillBranch branch;
    private final int requiredLevel;
    private final String ruName;
    private final String ruDescription;

    SkillNode(String id, SkillBranch branch, int requiredLevel, String ruName, String ruDescription) {
        this.id = id;
        this.branch = branch;
        this.requiredLevel = requiredLevel;
        this.ruName = ruName;
        this.ruDescription = ruDescription;
    }

    public String getId() {
        return this.id;
    }

    public SkillBranch getBranch() {
        return this.branch;
    }

    public int getRequiredLevel() {
        return this.requiredLevel;
    }

    public String getRuName() {
        return this.ruName;
    }

    public String getRuDescription() {
        return this.ruDescription;
    }

    public static SkillNode byId(String id) {
        for (SkillNode node : values()) {
            if (node.id.equals(id)) {
                return node;
            }
        }
        return null;
    }
}
