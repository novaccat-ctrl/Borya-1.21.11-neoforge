package com.borya.relationships;

public enum RelationshipTier {
    STRANGER("Незнакомец", 0),
    ACQUAINTANCE("Знакомый", 20),
    COMPANION("Напарник", 45),
    TRUSTED_FRIEND("Верный друг", 70),
    SOULBOUND("Близкий соратник", 90);

    private final String ruTitle;
    private final int minCombinedScore;

    RelationshipTier(String ruTitle, int minCombinedScore) {
        this.ruTitle = ruTitle;
        this.minCombinedScore = minCombinedScore;
    }

    public String getRuTitle() {
        return this.ruTitle;
    }

    public static RelationshipTier fromScores(int trust, int friendship) {
        int avg = (trust + friendship) / 2;
        RelationshipTier result = STRANGER;
        for (RelationshipTier tier : values()) {
            if (avg >= tier.minCombinedScore) {
                result = tier;
            }
        }
        return result;
    }
}
