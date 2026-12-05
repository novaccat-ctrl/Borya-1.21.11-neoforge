package com.borya.ai.planner;

import com.borya.ai.decision.GoalType;

import java.util.ArrayList;
import java.util.List;

public final class ActionPlan {

    private final GoalType goal;
    private final List<ActionStep> steps;
    private int currentIndex;
    private int failureCount;

    public ActionPlan(GoalType goal, List<ActionStep> steps) {
        this.goal = goal;
        this.steps = new ArrayList<>(steps);
    }

    public GoalType getGoal() {
        return this.goal;
    }

    public boolean isComplete() {
        return this.currentIndex >= this.steps.size();
    }

    public ActionStep currentStep() {
        if (isComplete()) {
            return null;
        }
        return this.steps.get(this.currentIndex);
    }

    public void advanceStep() {
        this.currentIndex++;
        this.failureCount = 0;
    }

    public void recordFailure() {
        this.failureCount++;
    }

    public int getFailureCount() {
        return this.failureCount;
    }

    public int size() {
        return this.steps.size();
    }
}
