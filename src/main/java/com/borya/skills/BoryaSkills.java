package com.borya.skills;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class BoryaSkills {

    public static final Codec<BoryaSkills> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("skillPoints").forGetter(s -> s.skillPoints),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("levels").forGetter(BoryaSkills::levelsMap),
            Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("xp").forGetter(BoryaSkills::xpMap),
            Codec.STRING.listOf().fieldOf("unlocked").forGetter(BoryaSkills::unlockedIds)
    ).apply(instance, BoryaSkills::fromCodecData));

    private final EnumMap<SkillBranch, Integer> levels = new EnumMap<>(SkillBranch.class);
    private final EnumMap<SkillBranch, Integer> xp = new EnumMap<>(SkillBranch.class);
    private final Set<SkillNode> unlocked = EnumSet.noneOf(SkillNode.class);
    private int skillPoints = 1;

    public BoryaSkills() {
        for (SkillBranch branch : SkillBranch.values()) {
            this.levels.put(branch, 1);
            this.xp.put(branch, 0);
        }
    }

    private static BoryaSkills fromCodecData(int points, Map<String, Integer> lvlMap, Map<String, Integer> xpMap, List<String> unlockedIds) {
        BoryaSkills s = new BoryaSkills();
        s.skillPoints = Math.max(0, points);
        for (SkillBranch b : SkillBranch.values()) {
            s.levels.put(b, Math.max(1, lvlMap.getOrDefault(b.name(), 1)));
            s.xp.put(b, Math.max(0, xpMap.getOrDefault(b.name(), 0)));
        }
        for (String id : unlockedIds) {
            SkillNode node = SkillNode.byId(id);
            if (node != null) s.unlocked.add(node);
        }
        return s;
    }

    public void copyFrom(BoryaSkills other) {
        this.skillPoints = other.skillPoints;
        this.levels.putAll(other.levels);
        this.xp.putAll(other.xp);
        this.unlocked.clear();
        this.unlocked.addAll(other.unlocked);
    }

    private Map<String, Integer> levelsMap() {
        Map<String, Integer> m = new HashMap<>();
        this.levels.forEach((k, v) -> m.put(k.name(), v));
        return m;
    }

    private Map<String, Integer> xpMap() {
        Map<String, Integer> m = new HashMap<>();
        this.xp.forEach((k, v) -> m.put(k.name(), v));
        return m;
    }

    public int getLevel(SkillBranch branch) {
        return this.levels.getOrDefault(branch, 1);
    }

    public int getXp(SkillBranch branch) {
        return this.xp.getOrDefault(branch, 0);
    }

    public int getXpForNextLevel(SkillBranch branch) {
        int lvl = getLevel(branch);
        return 40 + (lvl - 1) * 30;
    }

    public int getSkillPoints() {
        return this.skillPoints;
    }

    public boolean isUnlocked(SkillNode node) {
        return this.unlocked.contains(node);
    }

    public boolean grantXp(SkillBranch branch, int amount) {
        if (amount <= 0) {
            return false;
        }
        int currentXp = getXp(branch) + amount;
        boolean leveledUp = false;
        while (currentXp >= getXpForNextLevel(branch)) {
            currentXp -= getXpForNextLevel(branch);
            this.levels.put(branch, getLevel(branch) + 1);
            this.skillPoints++;
            leveledUp = true;
        }
        this.xp.put(branch, currentXp);
        return leveledUp;
    }

    public boolean canUnlock(SkillNode node) {
        if (isUnlocked(node) || this.skillPoints <= 0 || getLevel(node.getBranch()) < node.getRequiredLevel()) {
            return false;
        }
        SkillNode prereq = node.getPrerequisite();
        return prereq == null || isUnlocked(prereq);
    }

    public boolean hasAvailableInBranch(SkillBranch branch) {
        if (this.skillPoints <= 0) {
            return false;
        }
        for (SkillNode node : SkillNode.values()) {
            if (node.getBranch() == branch && canUnlock(node)) {
                return true;
            }
        }
        return false;
    }

    public boolean unlock(SkillNode node) {
        if (!canUnlock(node)) {
            return false;
        }
        this.skillPoints--;
        this.unlocked.add(node);
        return true;
    }

    public int[] levelsArray() {
        SkillBranch[] branches = SkillBranch.values();
        int[] out = new int[branches.length];
        for (int i = 0; i < branches.length; i++) {
            out[i] = getLevel(branches[i]);
        }
        return out;
    }

    public int[] xpArray() {
        SkillBranch[] branches = SkillBranch.values();
        int[] out = new int[branches.length];
        for (int i = 0; i < branches.length; i++) {
            out[i] = getXp(branches[i]);
        }
        return out;
    }

    public List<String> unlockedIds() {
        return this.unlocked.stream().map(SkillNode::getId).toList();
    }

    public void save(ValueOutput output) {
        output.putInt("skill_points", this.skillPoints);
        for (SkillBranch branch : SkillBranch.values()) {
            output.putInt("skill_lvl_" + branch.name(), getLevel(branch));
            output.putInt("skill_xp_" + branch.name(), getXp(branch));
        }
        output.putString("skill_unlocked", String.join(",", unlockedIds()));
    }

    public void load(ValueInput input) {
        this.skillPoints = Math.max(0, input.getIntOr("skill_points", 1));
        for (SkillBranch branch : SkillBranch.values()) {
            this.levels.put(branch, Math.max(1, input.getIntOr("skill_lvl_" + branch.name(), 1)));
            this.xp.put(branch, Math.max(0, input.getIntOr("skill_xp_" + branch.name(), 0)));
        }
        this.unlocked.clear();
        String raw = input.getStringOr("skill_unlocked", "");
        if (!raw.isEmpty()) {
            for (String token : raw.split(",")) {
                SkillNode node = SkillNode.byId(token.trim());
                if (node != null) {
                    this.unlocked.add(node);
                }
            }
        }
    }
}
