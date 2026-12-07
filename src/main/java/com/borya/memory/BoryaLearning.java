package com.borya.memory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.HashMap;
import java.util.Map;

public final class BoryaLearning {

    public static final Codec<BoryaLearning> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.DOUBLE.fieldOf("playerNightHomeHabit").forGetter(l -> l.playerNightHomeHabit),
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("foodPreferences").forGetter(l -> l.foodPreferences),
            Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("regionRisk").forGetter(l -> l.regionRisk),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("chestRoles").forGetter(l -> l.chestRoles)
    ).apply(instance, BoryaLearning::new));

    private double playerNightHomeHabit;
    private final Map<String, Double> foodPreferences;
    private final Map<String, Double> regionRisk;
    private final Map<String, String> chestRoles;

    public BoryaLearning() {
        this(0.25D, new HashMap<>(), new HashMap<>(), new HashMap<>());
    }

    private BoryaLearning(
            double playerNightHomeHabit,
            Map<String, Double> foodPreferences,
            Map<String, Double> regionRisk,
            Map<String, String> chestRoles
    ) {
        this.playerNightHomeHabit = clamp01(playerNightHomeHabit);
        this.foodPreferences = new HashMap<>(foodPreferences);
        this.regionRisk = new HashMap<>(regionRisk);
        this.chestRoles = new HashMap<>(chestRoles);
    }

    public void observePlayerAtHomeAtNight(boolean atHome) {
        double delta = atHome ? 0.06D : -0.02D;
        this.playerNightHomeHabit = clamp01(this.playerNightHomeHabit + delta);
    }

    public void copyFrom(BoryaLearning other) {
        this.playerNightHomeHabit = other.playerNightHomeHabit;
        this.foodPreferences.clear();
        this.foodPreferences.putAll(other.foodPreferences);
        this.regionRisk.clear();
        this.regionRisk.putAll(other.regionRisk);
        this.chestRoles.clear();
        this.chestRoles.putAll(other.chestRoles);
    }

    public double getPlayerNightHomeHabit() {
        return this.playerNightHomeHabit;
    }

    public void reinforceFoodGift(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return;
        }
        double current = this.foodPreferences.getOrDefault(itemId, 1.0D);
        this.foodPreferences.put(itemId, Math.min(3.0D, current + 0.25D));
    }

    public double getFoodPreference(String itemId) {
        return this.foodPreferences.getOrDefault(itemId, 1.0D);
    }

    public void recordDangerAt(BlockPos pos) {
        String key = chunkRegionKey(pos);
        double current = this.regionRisk.getOrDefault(key, 0.0D);
        this.regionRisk.put(key, Math.min(1.0D, current + 0.25D));
    }

    public void decayDangerAt(BlockPos pos) {
        String key = chunkRegionKey(pos);
        Double current = this.regionRisk.get(key);
        if (current != null) {
            double next = current - 0.05D;
            if (next <= 0.01D) {
                this.regionRisk.remove(key);
            } else {
                this.regionRisk.put(key, next);
            }
        }
    }

    public double getRegionRisk(BlockPos pos) {
        return this.regionRisk.getOrDefault(chunkRegionKey(pos), 0.0D);
    }

    public void learnChestRole(BlockPos pos, String role) {
        this.chestRoles.put(posKey(pos), role);
    }

    public String getChestRole(BlockPos pos) {
        return this.chestRoles.getOrDefault(posKey(pos), "general");
    }

    public void save(ValueOutput output) {
        output.store("borya_learning", CODEC, this);
    }

    public void load(ValueInput input) {
        input.read("borya_learning", CODEC).ifPresent(loaded -> {
            this.playerNightHomeHabit = loaded.playerNightHomeHabit;
            this.foodPreferences.clear();
            this.foodPreferences.putAll(loaded.foodPreferences);
            this.regionRisk.clear();
            this.regionRisk.putAll(loaded.regionRisk);
            this.chestRoles.clear();
            this.chestRoles.putAll(loaded.chestRoles);
        });
    }

    private static String chunkRegionKey(BlockPos pos) {
        return (pos.getX() >> 4) + ":" + (pos.getZ() >> 4);
    }

    private static String posKey(BlockPos pos) {
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static double clamp01(double v) {
        return Math.max(0.0D, Math.min(1.0D, v));
    }
}
