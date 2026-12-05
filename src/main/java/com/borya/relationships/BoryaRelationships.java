package com.borya.relationships;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class BoryaRelationships {

    private int trust = 25;
    private int friendship = 25;
    private int homeAttachment = 15;
    private int interactionLevel = 10;
    private int walledInWarnings = 0;

    public RelationshipTier getTier() {
        return RelationshipTier.fromScores(this.trust, this.friendship);
    }

    public void onGiftReceived(boolean favorite) {
        this.trust = clamp(this.trust + (favorite ? 5 : 3));
        this.friendship = clamp(this.friendship + (favorite ? 7 : 4));
        this.interactionLevel = clamp(this.interactionLevel + 4);
    }

    public void onAdventureTogether() {
        this.trust = clamp(this.trust + 2);
        this.friendship = clamp(this.friendship + 3);
        this.interactionLevel = clamp(this.interactionLevel + 2);
    }

    public void onHelpedPlayerOrRevived() {
        this.trust = clamp(this.trust + 4);
        this.friendship = clamp(this.friendship + 4);
    }

    public void onReturnedAfterLongAbsence() {
        this.friendship = clamp(this.friendship + 3);
        this.interactionLevel = clamp(this.interactionLevel + 3);
    }

    public void onHomeEstablished() {
        this.homeAttachment = clamp(this.homeAttachment + 15);
    }

    public void onNearHomeTick() {
        this.homeAttachment = clamp(this.homeAttachment + 1);
    }

    public void onFriendlyFireOrHarm() {
        this.trust = clamp(this.trust - 8);
        this.friendship = clamp(this.friendship - 6);
    }

    public boolean onWalledInDetected() {
        this.walledInWarnings++;
        this.trust = clamp(this.trust - 18);
        this.friendship = clamp(this.friendship - 15);
        return this.walledInWarnings >= 2;
    }

    public boolean isWillingToFightForOwner() {
        return this.trust >= 30;
    }

    public int getTrust() {
        return this.trust;
    }

    public int getFriendship() {
        return this.friendship;
    }

    public int getHomeAttachment() {
        return this.homeAttachment;
    }

    public int getInteractionLevel() {
        return this.interactionLevel;
    }

    public int getWalledInWarnings() {
        return this.walledInWarnings;
    }

    public void save(ValueOutput output) {
        output.putInt("rel_trust", this.trust);
        output.putInt("rel_friendship", this.friendship);
        output.putInt("rel_home", this.homeAttachment);
        output.putInt("rel_interaction", this.interactionLevel);
        output.putInt("rel_walled_warnings", this.walledInWarnings);
    }

    public void load(ValueInput input) {
        this.trust = clamp(input.getIntOr("rel_trust", 25));
        this.friendship = clamp(input.getIntOr("rel_friendship", 25));
        this.homeAttachment = clamp(input.getIntOr("rel_home", 15));
        this.interactionLevel = clamp(input.getIntOr("rel_interaction", 10));
        this.walledInWarnings = Math.max(0, input.getIntOr("rel_walled_warnings", 0));
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(100, v));
    }
}
