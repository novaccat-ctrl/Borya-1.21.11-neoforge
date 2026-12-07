package com.borya.ai.decision;

import com.borya.ai.WorldSnapshot;
import com.borya.memory.BoryaLearning;
import com.borya.needs.BoryaNeeds;
import com.borya.needs.NeedType;
import com.borya.relationships.BoryaRelationships;
import com.borya.skills.BoryaSkills;
import com.borya.skills.SkillNode;

import java.util.EnumMap;
import java.util.Map;

public final class UtilityScorer {

    public record Selection(GoalType goal, double score, boolean switched) {
    }

    private UtilityScorer() {
    }

    public static Selection selectGoal(
            GoalType currentGoal,
            long ticksOnCurrentGoal,
            int minHoldTicks,
            boolean explicitWaitMode,
            boolean explicitFollowMode,
            GoalType playerRequestedGoal,
            boolean hasKnownHome,
            WorldSnapshot snap,
            BoryaNeeds needs,
            BoryaSkills skills,
            BoryaRelationships rel,
            BoryaLearning learning,
            boolean canCraftSomething,
            boolean autonomyEnabled,
            boolean farmingEnabled,
            boolean miningEnabled
    ) {
        if (explicitWaitMode) {
            return new Selection(GoalType.WAIT_AT_POST, 100.0D, currentGoal != GoalType.WAIT_AT_POST);
        }

        Map<GoalType, Double> scores = new EnumMap<>(GoalType.class);

        if (snap.dangerExplosiveOrBeeNearby()) {
            scores.put(GoalType.FLEE_DANGER, 99.0D);
        } else if (snap.hostileCount() > 0) {
            boolean canFight = skills.isUnlocked(SkillNode.FRIEND_COMBAT_SUPPORT)
                    && rel.isWillingToFightForOwner()
                    && snap.hasWeapon()
                    && snap.healthRatio() > 0.50D;
            if (canFight && snap.ownerPresent() && snap.distanceToOwner() < 14.0D) {
                scores.put(GoalType.DEFEND_OWNER, 95.0D);
            } else {
                double fleeUrgency = 88.0D + (1.0D - snap.healthRatio()) * 20.0D;
                if (skills.isUnlocked(SkillNode.EXPLORE_DANGER_SENSE)) {
                    fleeUrgency += 5.0D;
                }
                scores.put(GoalType.FLEE_DANGER, fleeUrgency);
            }
        }

        // Если игрок спит на кровати — Боря идёт спать в свою кровать немедленно
        double fatigue = needs.get(NeedType.FATIGUE);
        double nightSleepBoost = snap.isNight() ? 58.0D + learning.getPlayerNightHomeHabit() * 12.0D : 0.0D;
        double ownerSleepBoost = snap.ownerSleeping() ? 90.0D : 0.0D;
        double rainBias = snap.isRaining() ? 14.0D : 0.0D;

        if ((hasKnownHome && !snap.nearHome()) && (snap.ownerSleeping() || fatigue > 55.0D || snap.isNight() || snap.isRaining())) {
            scores.put(GoalType.RETURN_HOME_AND_REST, Math.max(ownerSleepBoost, nightSleepBoost + fatigue * 0.40D + rainBias));
        } else if (snap.ownerSleeping() || fatigue > 62.0D || (snap.isNight() && (snap.nearHome() || snap.nearestBedPos() != null))) {
            scores.put(GoalType.SLEEP_OR_REST, Math.max(ownerSleepBoost, nightSleepBoost + fatigue * 0.45D));
        }

        double hunger = needs.get(NeedType.HUNGER);
        if (snap.hasFoodInInventory() && hunger < 58.0D) {
            scores.put(GoalType.EAT_FOOD, (65.0D - hunger) * 1.45D);
        } else if (!snap.hasFoodInInventory() && hunger < 45.0D && snap.nearestFoodAnimalPos() != null) {
            scores.put(GoalType.HUNT_FOOD, 68.0D + (45.0D - hunger) * 0.6D);
        }

        if (snap.ownerHungry() && snap.hasFoodInInventory()) {
            scores.put(GoalType.SHARE_FOOD, 72.0D);
        }

        if (explicitFollowMode && snap.ownerPresent()) {
            if (snap.distanceToOwner() > 4.5D) {
                double socialDeficit = Math.max(0.0D, 80.0D - needs.get(NeedType.SOCIAL));
                double distBonus = Math.min(40.0D, snap.distanceToOwner() * 2.4D);
                scores.put(GoalType.FOLLOW_OWNER, 48.0D + distBonus + socialDeficit * 0.2D);
            } else {
                scores.put(GoalType.FOLLOW_OWNER, 16.0D);
            }
        }

        if (autonomyEnabled) {
            double autonomy = needs.get(NeedType.AUTONOMY);
            double exploration = needs.get(NeedType.EXPLORATION);

            if (snap.nearestItemDropPos() != null || (snap.inventoryAlmostFull() && snap.nearestChestPos() != null)) {
                scores.put(GoalType.PICKUP_AND_STORE, 48.0D + (snap.inventoryAlmostFull() ? 18.0D : 0.0D));
            }
            if (snap.nearestChestPos() != null && (!snap.hasFoodInInventory() || !snap.hasPickaxe() || autonomy > 42.0D)) {
                double chestUrgency = (!snap.hasFoodInInventory() && hunger < 48.0D) ? 62.0D : (34.0D + autonomy * 0.25D);
                scores.put(GoalType.INSPECT_CHEST, chestUrgency);
            }
            if (farmingEnabled && snap.nearestMatureCropPos() != null) {
                scores.put(GoalType.TEND_FARM, 42.0D + autonomy * 0.35D
                        + (skills.isUnlocked(SkillNode.FARMING_HARVEST) ? 10.0D : 0.0D));
            }
            if (snap.nearestBreedableAnimalPos() != null && snap.hasAnimalFeed()) {
                scores.put(GoalType.TEND_ANIMALS, 40.0D + autonomy * 0.30D
                        + (skills.isUnlocked(SkillNode.HUSBANDRY_FEEDING) ? 10.0D : 0.0D));
            }
            if (!snap.isRaining() && snap.nearestLogPos() != null && (snap.hasAxe() || autonomy > 45.0D)) {
                scores.put(GoalType.CHOP_TREE, 36.0D + autonomy * 0.32D);
            }
            if (miningEnabled && snap.nearestOrePos() != null && snap.hasPickaxe()
                    && (skills.isUnlocked(SkillNode.MINE_DARKNESS_SIGHT) || !snap.isNight())) {
                scores.put(GoalType.MINE_ORE, 38.0D + autonomy * 0.32D);
            }
            if (canCraftSomething && (snap.nearestCraftingTablePos() != null || snap.nearHome())) {
                scores.put(GoalType.CRAFT_GEAR, 46.0D + autonomy * 0.30D);
            }
            if (hunger > 35.0D && fatigue < 75.0D) {
                double riskPenalty = snap.currentRegionRisk() * 25.0D;
                scores.put(GoalType.EXPLORE_AREA, Math.max(18.0D, 32.0D + exploration * 0.45D - riskPenalty));
            }
        }

        if (playerRequestedGoal != null) {
            scores.merge(playerRequestedGoal, 45.0D, Double::sum);
        }

        scores.putIfAbsent(GoalType.IDLE_OBSERVE, 10.0D);

        GoalType bestGoal = GoalType.IDLE_OBSERVE;
        double bestScore = -1.0D;
        for (Map.Entry<GoalType, Double> entry : scores.entrySet()) {
            double candidateScore = entry.getValue();
            if (entry.getKey() == currentGoal) {
                candidateScore += 8.0D;
            }
            if (candidateScore > bestScore) {
                bestScore = candidateScore;
                bestGoal = entry.getKey();
            }
        }

        if (currentGoal != null && bestGoal != currentGoal && !bestGoal.isCritical() && ticksOnCurrentGoal < minHoldTicks) {
            return new Selection(currentGoal, scores.getOrDefault(currentGoal, bestScore), false);
        }

        return new Selection(bestGoal, bestScore, bestGoal != currentGoal);
    }
}
