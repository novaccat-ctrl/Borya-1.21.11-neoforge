package com.borya.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class BoryaConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue AUTO_SPAWN_ON_FIRST_JOIN;
    public static final ModConfigSpec.DoubleValue START_FOLLOW_DISTANCE;
    public static final ModConfigSpec.DoubleValue STOP_FOLLOW_DISTANCE;
    public static final ModConfigSpec.DoubleValue SPRINT_FOLLOW_DISTANCE;
    public static final ModConfigSpec.DoubleValue TELEPORT_DISTANCE;
    public static final ModConfigSpec.IntValue FOLLOW_RECALC_TICKS;

    public static final ModConfigSpec.IntValue PERCEPTION_INTERVAL_TICKS;
    public static final ModConfigSpec.IntValue DECISION_INTERVAL_TICKS;
    public static final ModConfigSpec.IntValue MIN_GOAL_HOLD_TICKS;
    public static final ModConfigSpec.IntValue PERCEPTION_SCAN_RADIUS;
    public static final ModConfigSpec.IntValue MAX_PLAN_RETRIES;
    public static final ModConfigSpec.BooleanValue AUTONOMY_ENABLED;
    public static final ModConfigSpec.BooleanValue AUTONOMOUS_FARMING_ENABLED;
    public static final ModConfigSpec.BooleanValue AUTONOMOUS_MINING_ENABLED;
    public static final ModConfigSpec.BooleanValue DIAGNOSTIC_LOGGING;

    static {
        BUILDER.push("companion");
        AUTO_SPAWN_ON_FIRST_JOIN = BUILDER
                .comment("Автоматически призывать Борю рядом с игроком при первом входе в новый мир.")
                .define("autoSpawnOnFirstJoin", true);
        START_FOLLOW_DISTANCE = BUILDER
                .comment("Дистанция начала следования за владельцем.")
                .defineInRange("startFollowDistance", 5.0D, 2.0D, 24.0D);
        STOP_FOLLOW_DISTANCE = BUILDER
                .comment("Дистанция остановки рядом с владельцем.")
                .defineInRange("stopFollowDistance", 2.5D, 1.5D, 12.0D);
        SPRINT_FOLLOW_DISTANCE = BUILDER
                .comment("Дистанция ускоренного бега за владельцем.")
                .defineInRange("sprintFollowDistance", 11.0D, 4.0D, 48.0D);
        TELEPORT_DISTANCE = BUILDER
                .comment("Дистанция безопасной телепортации к владельцу при сильном отставании.")
                .defineInRange("teleportDistance", 26.0D, 12.0D, 96.0D);
        FOLLOW_RECALC_TICKS = BUILDER
                .comment("Интервал пересчёта маршрута следования (в тиках).")
                .defineInRange("followRecalcTicks", 8, 2, 40);
        BUILDER.pop();

        BUILDER.push("autonomy");
        AUTONOMY_ENABLED = BUILDER
                .comment("Включить полноценную автономность Бори (потребности, планировщик, хозяйство).")
                .define("autonomyEnabled", true);
        PERCEPTION_INTERVAL_TICKS = BUILDER
                .comment("Интервал обновления сенсорного снимка мира (в тиках).")
                .defineInRange("perceptionIntervalTicks", 20, 5, 100);
        DECISION_INTERVAL_TICKS = BUILDER
                .comment("Интервал пересмотра Utility AI (в тиках).")
                .defineInRange("decisionIntervalTicks", 20, 5, 100);
        MIN_GOAL_HOLD_TICKS = BUILDER
                .comment("Минимальное время удержания выбранной некритичной цели для защиты от метания.")
                .defineInRange("minGoalHoldTicks", 100, 20, 600);
        PERCEPTION_SCAN_RADIUS = BUILDER
                .comment("Радиус сканирования блоков и сущностей вокруг Бори.")
                .defineInRange("perceptionScanRadius", 12, 6, 24);
        MAX_PLAN_RETRIES = BUILDER
                .comment("Максимум повторных попыток шага плана при застревании.")
                .defineInRange("maxPlanRetries", 3, 1, 10);
        AUTONOMOUS_FARMING_ENABLED = BUILDER
                .comment("Разрешить Боре самостоятельно собирать созревший урожай и досаживать семена.")
                .define("autonomousFarmingEnabled", true);
        AUTONOMOUS_MINING_ENABLED = BUILDER
                .comment("Разрешить Боре добывать открытую руду рядом при наличии кирки.")
                .define("autonomousMiningEnabled", true);
        BUILDER.pop();

        BUILDER.push("diagnostics");
        DIAGNOSTIC_LOGGING = BUILDER
                .comment("Подробное журналирование метрик AI в лог сервера.")
                .define("diagnosticLogging", false);
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private BoryaConfig() {
    }
}
