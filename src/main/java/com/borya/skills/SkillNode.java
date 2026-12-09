package com.borya.skills;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

public enum SkillNode {
    // --- ШАХТЁРСТВО (5 тиров) ---
    MINE_DARKNESS_SIGHT("mine_sight", SkillBranch.MINING, 1, 1, 0, null, Items.WOODEN_PICKAXE,
            "Смелость под землёй", "Не боится спускаться в шахты и ищет открытую руду."),
    MINE_EXTRA_DROP("mine_extra", SkillBranch.MINING, 2, 2, 0, MINE_DARKNESS_SIGHT, Items.STONE_PICKAXE,
            "Аккуратная кирка", "25% шанс добыть дополнительный ресурс при добыче руды."),
    MINE_TORCH_MASTER("mine_torches", SkillBranch.MINING, 2, 2, 1, MINE_DARKNESS_SIGHT, Items.TORCH,
            "Шахтёрский свет", "Ставит факелы в темноте и бережёт прочность кирки."),
    MINE_VEIN_SENSE("mine_vein", SkillBranch.MINING, 3, 3, 0, MINE_EXTRA_DROP, Items.IRON_PICKAXE,
            "Чутьё на жилы", "Ищет золото и алмазы и предупреждает о руде над головой."),
    MINE_FORTUNE_PAW("mine_fortune", SkillBranch.MINING, 4, 4, 0, MINE_VEIN_SENSE, Items.DIAMOND_PICKAXE,
            "Счастливая лапка", "45% шанс удвоить добытую руду, включая золото и алмазы."),
    MINE_NETHERITE_MASTER("mine_netherite", SkillBranch.MINING, 5, 5, 0, MINE_FORTUNE_PAW, Items.NETHERITE_PICKAXE,
            "Мастер незерита", "65% шанс бонусной руды и ускоренная добыча под землёй."),

    // --- РЕМЕСЛО (5 тиров) ---
    CRAFT_BASIC_TOOLS("craft_tools", SkillBranch.CRAFTING, 1, 1, 0, null, Items.WOODEN_AXE,
            "Базовое ремесло", "Крафтит доски, палки, факелы, хлеб, верстак и деревянные инструменты."),
    CRAFT_ARMOR_REPAIR("craft_gear", SkillBranch.CRAFTING, 2, 2, 0, CRAFT_BASIC_TOOLS, Items.STONE_AXE,
            "Мастер инструментов", "Крафтит каменные и железные инструменты, меч, щит и печку."),
    CRAFT_SMELTER("craft_smelt", SkillBranch.CRAFTING, 2, 2, 1, CRAFT_BASIC_TOOLS, Items.FURNACE,
            "Умелый истопник", "Сам загружает руду и мясо в печку и забирает слитки."),
    CRAFT_ARMOR_SMITH("craft_armor", SkillBranch.CRAFTING, 3, 3, 0, CRAFT_ARMOR_REPAIR, Items.IRON_CHESTPLATE,
            "Бронник", "Надевает лучшую броню из рюкзака и бережёт снаряжение."),
    CRAFT_DIAMOND_ARTISAN("craft_diamond", SkillBranch.CRAFTING, 4, 4, 0, CRAFT_ARMOR_SMITH, Items.DIAMOND_AXE,
            "Алмазный мастер", "Умеет крафтить алмазные кирки и мечи из алмазов в рюкзаке."),
    CRAFT_MASTER_MENDING("craft_mending", SkillBranch.CRAFTING, 5, 5, 0, CRAFT_DIAMOND_ARTISAN, Items.NETHERITE_AXE,
            "Вечный инструмент", "Постепенно чинит свои инструменты и броню каждые 15 секунд."),

    // --- ЖИВОТНОВОДСТВО (5 тиров) ---
    HUSBANDRY_FEEDING("husbandry_feed", SkillBranch.HUSBANDRY, 1, 1, 0, null, Items.WHEAT,
            "Уход за скотом", "Кормит животных подходящим кормом и собирает яйца."),
    HUSBANDRY_BREEDING("husbandry_breed", SkillBranch.HUSBANDRY, 2, 2, 0, HUSBANDRY_FEEDING, Items.CARROT,
            "Разведение", "Приводит сытых животных в состояние размножения."),
    HUSBANDRY_SHEAR_MILK("husbandry_shear", SkillBranch.HUSBANDRY, 2, 2, 1, HUSBANDRY_FEEDING, Items.SHEARS,
            "Стрижка и дойка", "Стрижёт овец ножницами и доит коров в ведро."),
    HUSBANDRY_TWIN_BIRTH("husbandry_twin", SkillBranch.HUSBANDRY, 3, 3, 0, HUSBANDRY_BREEDING, Items.MILK_BUCKET,
            "Заботливый пастух", "Получает вдвое больше опыта при уходе за фермой."),
    HUSBANDRY_TAMER("husbandry_tamer", SkillBranch.HUSBANDRY, 4, 4, 0, HUSBANDRY_TWIN_BIRTH, Items.LEAD,
            "Друг зверей", "Восстанавливает бодрость, когда ухаживает за животными."),
    HUSBANDRY_MASTER("husbandry_master", SkillBranch.HUSBANDRY, 5, 5, 0, HUSBANDRY_TAMER, Items.GOLDEN_CARROT,
            "Мастер фермы", "Быстрее обслуживает загон и собирает редкие продукты."),

    // --- САДОВОДСТВО (5 тиров) ---
    FARMING_HARVEST("farm_harvest", SkillBranch.FARMING, 1, 1, 0, null, Items.WOODEN_HOE,
            "Сбор урожая", "Собирает созревшие культуры и подбирает выпавшие плоды."),
    FARMING_REPLANT("farm_replant", SkillBranch.FARMING, 2, 2, 0, FARMING_HARVEST, Items.STONE_HOE,
            "Заботливый пахарь", "Сразу досаживает семена на грядку после сбора урожая."),
    FARMING_FERTILIZER("farm_bonemeal", SkillBranch.FARMING, 3, 3, 0, FARMING_REPLANT, Items.IRON_HOE,
            "Удобрение грядок", "Использует костную муку из рюкзака для ускорения роста."),
    FARMING_BOUNTIFUL("farm_bounty", SkillBranch.FARMING, 4, 4, 0, FARMING_FERTILIZER, Items.DIAMOND_HOE,
            "Щедрый урожай", "40% шанс получить дополнительный урожай с каждой грядки."),
    FARMING_GOLDEN_GREEN("farm_golden", SkillBranch.FARMING, 5, 5, 0, FARMING_BOUNTIFUL, Items.NETHERITE_HOE,
            "Благословение земли", "Шанс найти золотую морковь или яблоко при сборе урожая."),

    // --- ИССЛЕДОВАНИЕ И БОЙ (5 тиров) ---
    EXPLORE_PATHFINDER("explore_path", SkillBranch.EXPLORATION, 1, 1, 0, null, Items.WOODEN_SWORD,
            "Следопыт", "Расширяет радиус поиска, строит мостики через воду и запоминает места."),
    EXPLORE_DANGER_SENSE("explore_sense", SkillBranch.EXPLORATION, 2, 2, 0, EXPLORE_PATHFINDER, Items.STONE_SWORD,
            "Чутьё путника", "Раньше замечает угрозы и быстрее уходит из опасных зон."),
    EXPLORE_ARCHER("explore_archer", SkillBranch.EXPLORATION, 2, 2, 1, EXPLORE_PATHFINDER, Items.BOW,
            "Меткий стрелок", "Увеличивает урон лука и даёт 35% шанс не потратить стрелу."),
    EXPLORE_SHIELD_GUARD("explore_shield", SkillBranch.EXPLORATION, 3, 3, 0, EXPLORE_DANGER_SENSE, Items.IRON_SWORD,
            "Железная защита", "Умело прикрывается щитом и получает на 20% меньше урона."),
    EXPLORE_SWIFT_PAWS("explore_swift", SkillBranch.EXPLORATION, 4, 4, 0, EXPLORE_SHIELD_GUARD, Items.DIAMOND_SWORD,
            "Стремительные лапы", "Увеличивает базовую скорость передвижения на 15%."),
    EXPLORE_APEX_GUARD("explore_apex", SkillBranch.EXPLORATION, 5, 5, 0, EXPLORE_SWIFT_PAWS, Items.NETHERITE_SWORD,
            "Непоколебимый страж", "Повышает базовую атаку в бою до 6.0 единиц."),

    // --- ДРУЖБА (5 тиров) ---
    FRIEND_COMBAT_SUPPORT("friend_combat", SkillBranch.FRIENDSHIP, 1, 1, 0, null, Items.BONE,
            "Заступник", "Готов защищать владельца от враждебных мобов."),
    FRIEND_QUICK_RECOVERY("friend_heal", SkillBranch.FRIENDSHIP, 2, 2, 0, FRIEND_COMBAT_SUPPORT, Items.COOKED_COD,
            "Верное плечо", "Быстрее восстанавливает здоровье и силы рядом с домом и игроком."),
    FRIEND_FOOD_SHARER("friend_share", SkillBranch.FRIENDSHIP, 3, 3, 0, FRIEND_QUICK_RECOVERY, Items.BREAD,
            "Щедрый друг", "Чаще делится едой с проголодавшимся владельцем."),
    FRIEND_WARM_AURA("friend_aura", SkillBranch.FRIENDSHIP, 4, 4, 0, FRIEND_FOOD_SHARER, Items.GOLDEN_APPLE,
            "Пушистая аура", "Делится теплом: лечит раненого владельца рядом (Регенерация I)."),
    FRIEND_NINE_LIVES("friend_nine_lives", SkillBranch.FRIENDSHIP, 5, 5, 0, FRIEND_WARM_AURA, Items.TOTEM_OF_UNDYING,
            "Девять жизней", "Увеличивает максимальное здоровье питомца до 26 HP (13 сердец).");

    private final String id;
    private final SkillBranch branch;
    private final int requiredLevel;
    private final int tier;
    private final int row;
    @Nullable
    private final SkillNode prerequisite;
    private final Item iconItem;
    private final String ruName;
    private final String ruDescription;

    SkillNode(String id, SkillBranch branch, int requiredLevel, int tier, int row,
              @Nullable SkillNode prerequisite, Item iconItem, String ruName, String ruDescription) {
        this.id = id;
        this.branch = branch;
        this.requiredLevel = requiredLevel;
        this.tier = tier;
        this.row = row;
        this.prerequisite = prerequisite;
        this.iconItem = iconItem;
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

    public int getTier() {
        return this.tier;
    }

    public int getRow() {
        return this.row;
    }

    @Nullable
    public SkillNode getPrerequisite() {
        return this.prerequisite;
    }

    public Item getIconItem() {
        return this.iconItem;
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
