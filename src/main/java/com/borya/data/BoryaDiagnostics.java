package com.borya.data;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class BoryaDiagnostics {

    private final Deque<String> recentEvents = new ArrayDeque<>();
    private double lastPerceptionMs;
    private double lastDecisionMs;
    private int stuckCount;
    private int abandonedPlansCount;
    private int completedPlansCount;
    private int ticksMeasured;

    public void recordPerceptionTimeNs(long ns) {
        this.lastPerceptionMs = ns / 1_000_000.0D;
        this.ticksMeasured++;
    }

    public void recordDecisionTimeNs(long ns) {
        this.lastDecisionMs = ns / 1_000_000.0D;
    }

    public void recordStuck(String reason) {
        this.stuckCount++;
        pushEvent("STUCK: " + reason);
    }

    public void recordPlanAbandoned(String goal) {
        this.abandonedPlansCount++;
        pushEvent("ABANDONED: " + goal);
    }

    public void recordPlanCompleted(String goal) {
        this.completedPlansCount++;
        pushEvent("DONE: " + goal);
    }

    public void recordNote(String note) {
        pushEvent(note);
    }

    private void pushEvent(String event) {
        if (this.recentEvents.size() >= 12) {
            this.recentEvents.removeFirst();
        }
        this.recentEvents.addLast(event);
    }

    public double getLastPerceptionMs() {
        return this.lastPerceptionMs;
    }

    public double getLastDecisionMs() {
        return this.lastDecisionMs;
    }

    public int getStuckCount() {
        return this.stuckCount;
    }

    public int getAbandonedPlansCount() {
        return this.abandonedPlansCount;
    }

    public int getCompletedPlansCount() {
        return this.completedPlansCount;
    }

    public List<String> getRecentEvents() {
        return new ArrayList<>(this.recentEvents);
    }

    public String formatSummary() {
        return String.format(
                "Восприятие: %.2f мс | Решение: %.2f мс | Выполнено планов: %d | Срывов: %d | Застреваний: %d | Замеров: %d",
                this.lastPerceptionMs,
                this.lastDecisionMs,
                this.completedPlansCount,
                this.abandonedPlansCount,
                this.stuckCount,
                this.ticksMeasured
        );
    }
}
