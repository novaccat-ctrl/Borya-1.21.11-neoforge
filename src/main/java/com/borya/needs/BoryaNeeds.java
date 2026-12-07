package com.borya.needs;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.EnumMap;
import java.util.Map;

public final class BoryaNeeds {

    private final EnumMap<NeedType, Double> values = new EnumMap<>(NeedType.class);

    public BoryaNeeds() {
        this.values.put(NeedType.HUNGER, 85.0D);
        this.values.put(NeedType.FATIGUE, 10.0D);
        this.values.put(NeedType.SAFETY, 95.0D);
        this.values.put(NeedType.REST, 90.0D);
        this.values.put(NeedType.SOCIAL, 75.0D);
        this.values.put(NeedType.EXPLORATION, 25.0D);
        this.values.put(NeedType.AUTONOMY, 30.0D);
    }

    public double get(NeedType type) {
        return this.values.getOrDefault(type, 50.0D);
    }

    public void set(NeedType type, double value) {
        this.values.put(type, clamp(value));
    }

    public void add(NeedType type, double delta) {
        set(type, get(type) + delta);
    }

    /**
     * Обновление раз в секунду в темпе, близком к игроку (~полный игровой день без резкого голодания).
     */
    public void updateSecond(
            boolean isActiveWork,
            boolean isNight,
            boolean isSleepingOrResting,
            boolean nearOwner,
            boolean nearHostiles,
            boolean atHome,
            double healthRatio
    ) {
        add(NeedType.HUNGER, isActiveWork ? -0.025D : -0.008D);

        if (isSleepingOrResting) {
            add(NeedType.FATIGUE, -2.5D);
            add(NeedType.REST, +2.6D);
        } else {
            double fatigueRate = isActiveWork ? 0.055D : 0.018D;
            if (isNight) {
                fatigueRate += 0.030D;
            }
            add(NeedType.FATIGUE, fatigueRate);
            add(NeedType.REST, -fatigueRate * 0.85D);
        }

        if (nearHostiles || healthRatio < 0.45D) {
            add(NeedType.SAFETY, -5.0D);
        } else if (atHome) {
            add(NeedType.SAFETY, +1.8D);
        } else {
            add(NeedType.SAFETY, +0.4D);
        }

        if (nearOwner) {
            add(NeedType.SOCIAL, +0.8D);
        } else {
            add(NeedType.SOCIAL, -0.15D);
        }

        if (!isSleepingOrResting && get(NeedType.HUNGER) > 35.0D && get(NeedType.FATIGUE) < 75.0D) {
            add(NeedType.EXPLORATION, +0.25D);
            add(NeedType.AUTONOMY, +0.30D);
        }
    }

    public void onAteFood(int nutrition) {
        add(NeedType.HUNGER, Math.max(10.0D, nutrition * 6.0D));
        add(NeedType.REST, +3.0D);
    }

    public void onSocialInteraction() {
        add(NeedType.SOCIAL, +15.0D);
    }

    public void onExploredNewArea() {
        add(NeedType.EXPLORATION, -22.0D);
    }

    public void onCompletedAutonomousTask() {
        add(NeedType.AUTONOMY, -25.0D);
    }

    public boolean isExhausted() {
        return get(NeedType.FATIGUE) >= 99.0D && get(NeedType.REST) <= 3.0D;
    }

    public double[] toArray() {
        NeedType[] all = NeedType.values();
        double[] out = new double[all.length];
        for (int i = 0; i < all.length; i++) {
            out[i] = get(all[i]);
        }
        return out;
    }

    public Map<NeedType, Double> snapshot() {
        return new EnumMap<>(this.values);
    }

    public void save(ValueOutput output) {
        for (NeedType type : NeedType.values()) {
            output.putDouble("need_" + type.name(), get(type));
        }
    }

    public void load(ValueInput input) {
        for (NeedType type : NeedType.values()) {
            set(type, input.getDoubleOr("need_" + type.name(), get(type)));
        }
    }

    private static double clamp(double value) {
        if (Double.isNaN(value)) {
            return 50.0D;
        }
        return Math.max(0.0D, Math.min(100.0D, value));
    }
}
