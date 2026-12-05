# Архитектура BORYA — Autonomous Companion

- `com.borya.BoryaMod`, `config` — регистрация сущности, предметов, сети, команд и конфигурации.
- `com.borya.ai` — `PerceptionSystem` (троттлинг + кэш), `BoryaBrain`, `UtilityScorer` (Utility AI + гистерезис + удержание цели), `GoapPlanner` (проверяемые планы).
- `com.borya.needs` — 7 числовых потребностей (`HUNGER`, `FATIGUE`, `SAFETY`, `REST`, `SOCIAL`, `EXPLORATION`, `AUTONOMY`).
- `com.borya.memory` — эпизодическая, пространственная, социальная, рабочая память, `BoryaLearning` и `BoryaWorldMemory` (`SavedData`).
- `com.borya.navigation` — безопасная навигация с детектором застреваний и обходом препятствий.
- `com.borya.skills`, `relationships`, `dialogue`, `inventory` — 6 веток навыков, уровни доверия, контекстные русские диалоги, реальный инвентарь на 18 слотов.
- `com.borya.networking`, `client` — синхронизация `CustomPacketPayload` и клиентский UI (`BoryaHubScreen`, `BoryaCommandWheelScreen`).
