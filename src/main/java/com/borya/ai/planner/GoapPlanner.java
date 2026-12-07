package com.borya.ai.planner;

import com.borya.ai.WorldSnapshot;
import com.borya.ai.decision.GoalType;
import com.borya.ai.planner.ActionStep.ActionType;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class GoapPlanner {

    private GoapPlanner() {
    }

    @Nullable
    public static ActionPlan buildPlan(GoalType goal, WorldSnapshot snap, @Nullable BlockPos homePos) {
        List<ActionStep> steps = new ArrayList<>();
        switch (goal) {
            case FLEE_DANGER -> {
                if (homePos != null && homePos.distSqr(snap.boryaPos()) < 2500.0D && !snap.dangerExplosiveOrBeeNearby()) {
                    steps.add(new ActionStep(ActionType.MOVE_TO, homePos, "Бегу в укрытие домой"));
                } else {
                    steps.add(new ActionStep(ActionType.FLEE_FROM_DANGER, snap.nearestHostilePos(), "Убегаю от угрозы"));
                }
            }
            case DEFEND_OWNER -> steps.add(new ActionStep(ActionType.ATTACK_NEAREST_HOSTILE, snap.nearestHostilePos(), "Защищаю владельца"));
            case SHARE_FOOD -> {
                if (!snap.ownerPresent() || !snap.hasFoodInInventory()) return null;
                if (snap.distanceToOwner() > 3.5D && snap.ownerPos() != null) {
                    steps.add(new ActionStep(ActionType.MOVE_TO, snap.ownerPos(), "Бегу угостить игрока"));
                }
                steps.add(new ActionStep(ActionType.GIVE_FOOD_TO_OWNER, snap.ownerPos(), "Делюсь едой"));
            }
            case HUNT_FOOD -> {
                if (snap.nearestFoodAnimalPos() == null) return null;
                steps.add(new ActionStep(ActionType.MOVE_TO, snap.nearestFoodAnimalPos(), "Охочусь за едой"));
                steps.add(new ActionStep(ActionType.HUNT_FOOD_ANIMAL, snap.nearestFoodAnimalPos(), "Добываю еду"));
            }
            case EAT_FOOD -> {
                if (!snap.hasFoodInInventory()) {
                    return null;
                }
                steps.add(new ActionStep(ActionType.EAT_INVENTORY_FOOD, null, "Достаю еду"));
            }
            case RETURN_HOME_AND_REST -> {
                BlockPos target = snap.nearestBedPos() != null ? snap.nearestBedPos() : homePos;
                if (target == null) {
                    return null;
                }
                steps.add(new ActionStep(ActionType.MOVE_TO, target, "Иду домой"));
                steps.add(new ActionStep(ActionType.REST_OR_SLEEP, target, "Сплю на кровати"));
            }
            case SLEEP_OR_REST -> {
                BlockPos bed = snap.nearestBedPos() != null ? snap.nearestBedPos() : homePos;
                if (bed != null && bed.distSqr(snap.boryaPos()) > 9.0D) {
                    steps.add(new ActionStep(ActionType.MOVE_TO, bed, "Подхожу к кровати"));
                }
                steps.add(new ActionStep(ActionType.REST_OR_SLEEP, bed, "Сплю на кровати"));
            }
            case FOLLOW_OWNER -> {
                if (!snap.ownerPresent()) {
                    return null;
                }
                steps.add(new ActionStep(ActionType.FOLLOW_OWNER, snap.ownerPos(), "Иду за игроком"));
            }
            case WAIT_AT_POST -> steps.add(new ActionStep(ActionType.WAIT_IN_PLACE, snap.boryaPos(), "Жду на месте"));
            case PICKUP_AND_STORE -> {
                if (snap.nearestItemDropPos() != null) {
                    steps.add(new ActionStep(ActionType.MOVE_TO, snap.nearestItemDropPos(), "Иду к предмету"));
                    steps.add(new ActionStep(ActionType.PICKUP_ITEM_DROP, snap.nearestItemDropPos(), "Подбираю предмет"));
                }
                if (snap.inventoryAlmostFull() && snap.nearestChestPos() != null) {
                    steps.add(new ActionStep(ActionType.MOVE_TO, snap.nearestChestPos(), "Иду к сундуку"));
                    steps.add(new ActionStep(ActionType.STORE_IN_CHEST, snap.nearestChestPos(), "Складываю лишнее в сундук"));
                }
            }
            case INSPECT_CHEST -> {
                if (snap.nearestChestPos() == null) {
                    return null;
                }
                steps.add(new ActionStep(ActionType.MOVE_TO, snap.nearestChestPos(), "Подхожу к сундуку"));
                steps.add(new ActionStep(ActionType.PEEK_IN_CHEST, snap.nearestChestPos(), "Заглядываю в сундук"));
            }
            case TEND_FARM -> {
                if (snap.nearestMatureCropPos() == null) {
                    return null;
                }
                steps.add(new ActionStep(ActionType.MOVE_TO, snap.nearestMatureCropPos(), "Иду к спелой грядке"));
                steps.add(new ActionStep(ActionType.HARVEST_CROP, snap.nearestMatureCropPos(), "Собираю урожай"));
            }
            case TEND_ANIMALS -> {
                if (snap.nearestBreedableAnimalPos() == null || !snap.hasAnimalFeed()) {
                    return null;
                }
                steps.add(new ActionStep(ActionType.MOVE_TO, snap.nearestBreedableAnimalPos(), "Подхожу к животному"));
                steps.add(new ActionStep(ActionType.FEED_ANIMAL, snap.nearestBreedableAnimalPos(), "Кормлю животное"));
            }
            case CHOP_TREE -> {
                if (snap.nearestLogPos() == null) {
                    return null;
                }
                steps.add(new ActionStep(ActionType.MOVE_TO, snap.nearestLogPos(), "Подхожу к дереву"));
                steps.add(new ActionStep(ActionType.CHOP_LOG_BLOCK, snap.nearestLogPos(), "Рублю дерево"));
            }
            case MINE_ORE -> {
                if (snap.nearestOrePos() == null || !snap.hasPickaxe()) {
                    return null;
                }
                steps.add(new ActionStep(ActionType.MOVE_TO, snap.nearestOrePos(), "Подхожу к руде"));
                steps.add(new ActionStep(ActionType.MINE_ORE_BLOCK, snap.nearestOrePos(), "Добываю руду"));
            }
            case CRAFT_GEAR -> {
                if (snap.nearestCraftingTablePos() != null) {
                    steps.add(new ActionStep(ActionType.MOVE_TO, snap.nearestCraftingTablePos(), "Подхожу к верстаку"));
                }
                steps.add(new ActionStep(ActionType.CRAFT_USEFUL_ITEM, snap.nearestCraftingTablePos(), "Мастерю предмет"));
            }
            case EXPLORE_AREA -> steps.add(new ActionStep(ActionType.WANDER_EXPLORE, null, "Любопытно гуляю"));
            case IDLE_OBSERVE -> steps.add(new ActionStep(ActionType.WAIT_IN_PLACE, snap.boryaPos(), "Стою рядом"));
        }

        if (steps.isEmpty()) {
            return null;
        }
        return new ActionPlan(goal, steps);
    }
}
