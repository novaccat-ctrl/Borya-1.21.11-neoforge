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

        double hunger = needs.get(NeedType.HUNGER);
        if (snap.hasFoodInInventory() && hunger < 58.0D) {
            scores.put(GoalType.EAT_FOOD, (65.0D - hunger) * 1.45D);
        }

        double fatigue = needs.get(NeedType.FATIGUE);
        double nightBias = snap.isNight() ? 22.0D + learning.getPlayerNightHomeHabit() * 14.0D : 0.0D;
        double rainBias = snap.isRaining() ? 12.0D : 0.0D;

        if (hasKnownHome && !snap.nearHome() && (fatigue > 55.0D || snap.isNight() || snap.isRaining())) {
            scores.put(GoalType.RETURN_HOME_AND_REST, fatigue * 0.65D + nightBias + rainBias);
        } else if (fatigue > 62.0D || (snap.isNight() && snap.nearHome())) {
            scores.put(GoalType.SLEEP_OR_REST, fatigue * 0.72D + nightBias * 0.8D);
        }

        if (explicitFollowMode && snap.ownerPresent()) {
            double socialDeficit = Math.max(0.0D, 80.0D - needs.get(NeedType.SOCIAL));
            double distBonus = Math.min(35.0D, snap.distanceToOwner() * 2.1D);
            scores.put(GoalType.FOLLOW_OWNER, 42.0D + distBonus + socialDeficit * 0.25D);
        }

        if (autonomyEnabled) {
            double autonomy = needs.get(NeedType.AUTONOMY);
            double exploration = needs.get(NeedType.EXPLORATION);

            if (snap.nearestItemDropPos() != null || (snap.inventoryAlmostFull() && snap.nearestChestPos() != null)) {
                scores.put(GoalType.PICKUP_AND_STORE, 46.0D + (snap.inventoryAlmostFull() ? 18.0D : 0.0D));
            }
            if (farmingEnabled && snap.nearestMatureCropPos() != null) {
                scores.put(GoalType.TEND_FARM, 40.0D + autonomy * 0.35D
                        + (skills.isUnlocked(SkillNode.FARMING_HARVEST) ? 10.0D : 0.0D));
            }
            if (snap.nearestBreedableAnimalPos() != null && snap.hasAnimalFeed()) {
                scores.put(GoalType.TEND_ANIMALS, 38.0D + autonomy * 0.30D
                        + (skills.isUnlocked(SkillNode.HUSBANDRY_FEEDING) ? 10.0D : 0.0D));
            }
            if (!snap.isRaining() && snap.nearestLogPos() != null && (snap.hasAxe() || autonomy > 55.0D)) {
                scores.put(GoalType.CHOP_TREE, 35.0D + autonomy * 0.30D);
            }
            if (miningEnabled && snap.nearestOrePos() != null && snap.hasPickaxe()
                    && (skills.isUnlocked(SkillNode.MINE_DARKNESS_SIGHT) || !snap.isNight())) {
                scores.put(GoalType.MINE_ORE, 37.0D + autonomy * 0.32D);
            }
            if (canCraftSomething && (snap.nearestCraftingTablePos() != null || snap.nearHome())) {
                scores.put(GoalType.CRAFT_GEAR, 41.0D + autonomy * 0.28D);
            }
            if (!snap.isNight() && hunger > 45.0D && fatigue < 65.0D) {
                double riskPenalty = snap.currentRegionRisk() * 25.0D;
                scores.put(GoalType.EXPLORE_AREA, Math.max(5.0D, 20.0D + exploration * 0.45D - riskPenalty));
            }
        }

        if (playerRequestedGoal != null) {
            scores.merge(playerRequestedGoal, 40.0D, Double::sum);
        }

        scores.putIfAbsent(GoalType.IDLE_OBSERVE, 12.0D);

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
