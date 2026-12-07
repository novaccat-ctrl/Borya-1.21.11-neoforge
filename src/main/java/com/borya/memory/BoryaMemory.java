package com.borya.memory;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class BoryaMemory {

    public static final int MAX_EPISODIC_ENTRIES = 64;
    public static final int MAX_SPATIAL_ENTRIES = 48;
    public static final int MAX_SOCIAL_NOTES = 24;

    public static final Codec<BoryaMemory> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MemoryEntry.CODEC.listOf().fieldOf("episodic").forGetter(m -> m.episodic),
            KnownLocation.CODEC.listOf().fieldOf("spatial").forGetter(m -> m.spatial),
            Codec.STRING.listOf().fieldOf("socialNotes").forGetter(m -> m.socialNotes)
    ).apply(instance, BoryaMemory::new));

    private final List<MemoryEntry> episodic;
    private final List<KnownLocation> spatial;
    private final List<String> socialNotes;

    private String workingGoal = "Ожидание";
    private String workingStep = "Осмотр";
    private String lastFailureReason = "";

    public BoryaMemory() {
        this(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
    }

    private BoryaMemory(List<MemoryEntry> episodic, List<KnownLocation> spatial, List<String> socialNotes) {
        this.episodic = new ArrayList<>(episodic);
        this.spatial = new ArrayList<>(spatial);
        this.socialNotes = new ArrayList<>(socialNotes);
    }

    public void addEpisode(long gameTime, String category, String summary, BlockPos pos, int importance) {
        int clampedImportance = Math.max(1, Math.min(5, importance));
        if (!this.episodic.isEmpty()) {
            MemoryEntry last = this.episodic.get(this.episodic.size() - 1);
            if (last.summary().equals(summary) && (gameTime - last.gameTime()) < 200L) {
                return;
            }
        }
        this.episodic.add(new MemoryEntry(gameTime, category, summary, pos.getX(), pos.getY(), pos.getZ(), clampedImportance));
        pruneEpisodic();
    }

    private void pruneEpisodic() {
        while (this.episodic.size() > MAX_EPISODIC_ENTRIES) {
            int victimIndex = 0;
            int minScore = Integer.MAX_VALUE;
            for (int i = 0; i < this.episodic.size(); i++) {
                MemoryEntry e = this.episodic.get(i);
                int score = e.importance() * 1000 + i;
                if (score < minScore) {
                    minScore = score;
                    victimIndex = i;
                }
            }
            this.episodic.remove(victimIndex);
        }
    }

    public void rememberLocation(String kind, String dimension, BlockPos pos, String label, int score) {
        if ("HOME".equals(kind) || "BED".equals(kind)) {
            this.spatial.removeIf(loc -> loc.kind().equals(kind));
        } else {
            for (int i = 0; i < this.spatial.size(); i++) {
                KnownLocation loc = this.spatial.get(i);
                if (loc.kind().equals(kind) && loc.dimension().equals(dimension)
                        && loc.toBlockPos().distSqr(pos) <= 4.0D) {
                    this.spatial.set(i, new KnownLocation(kind, dimension, pos.getX(), pos.getY(), pos.getZ(), label, score));
                    return;
                }
            }
        }
        this.spatial.add(new KnownLocation(kind, dimension, pos.getX(), pos.getY(), pos.getZ(), label, score));
        while (this.spatial.size() > MAX_SPATIAL_ENTRIES) {
            int idx = -1;
            for (int i = 0; i < this.spatial.size(); i++) {
                String k = this.spatial.get(i).kind();
                if (!"HOME".equals(k) && !"BED".equals(k)) {
                    idx = i;
                    break;
                }
            }
            if (idx >= 0) {
                this.spatial.remove(idx);
            } else {
                break;
            }
        }
    }

    public Optional<KnownLocation> findNearestLocation(String kind, String dimension, BlockPos from) {
        return this.spatial.stream()
                .filter(loc -> loc.kind().equals(kind) && loc.dimension().equals(dimension))
                .min(Comparator.comparingDouble(loc -> loc.toBlockPos().distSqr(from)));
    }

    public Optional<KnownLocation> getHome(String dimension) {
        return this.spatial.stream()
                .filter(loc -> "HOME".equals(loc.kind()) && loc.dimension().equals(dimension))
                .findFirst();
    }

    public void forgetBed() {
        this.spatial.removeIf(loc -> "BED".equals(loc.kind()));
    }

    public Optional<KnownLocation> getBed(String dimension) {
        return this.spatial.stream()
                .filter(loc -> "BED".equals(loc.kind()) && loc.dimension().equals(dimension))
                .findFirst();
    }

    public void addSocialNote(String note) {
        this.socialNotes.add(note);
        while (this.socialNotes.size() > MAX_SOCIAL_NOTES) {
            this.socialNotes.remove(0);
        }
    }

    public List<MemoryEntry> getRecentEpisodes(int limit) {
        int size = this.episodic.size();
        int from = Math.max(0, size - limit);
        List<MemoryEntry> out = new ArrayList<>();
        for (int i = size - 1; i >= from; i--) {
            out.add(this.episodic.get(i));
        }
        return out;
    }

    public List<KnownLocation> getSpatialSnapshot() {
        return List.copyOf(this.spatial);
    }

    public List<String> getSocialNotes() {
        return List.copyOf(this.socialNotes);
    }

    public void copyFrom(BoryaMemory other) {
        this.episodic.clear();
        this.episodic.addAll(other.episodic);
        this.spatial.clear();
        this.spatial.addAll(other.spatial);
        this.socialNotes.clear();
        this.socialNotes.addAll(other.socialNotes);
    }

    public int getEpisodicCount() {
        return this.episodic.size();
    }

    public void setWorkingState(String goal, String step) {
        this.workingGoal = goal;
        this.workingStep = step;
    }

    public void setLastFailureReason(String reason) {
        this.lastFailureReason = reason == null ? "" : reason;
    }

    public String getWorkingGoal() {
        return this.workingGoal;
    }

    public String getWorkingStep() {
        return this.workingStep;
    }

    public String getLastFailureReason() {
        return this.lastFailureReason;
    }

    public void save(ValueOutput output) {
        output.store("borya_memory", CODEC, this);
        output.putString("working_goal", this.workingGoal);
        output.putString("working_step", this.workingStep);
        output.putString("last_failure", this.lastFailureReason);
    }

    public void load(ValueInput input) {
        input.read("borya_memory", CODEC).ifPresent(loaded -> {
            this.episodic.clear();
            this.episodic.addAll(loaded.episodic);
            this.spatial.clear();
            this.spatial.addAll(loaded.spatial);
            this.socialNotes.clear();
            this.socialNotes.addAll(loaded.socialNotes);
        });
        this.workingGoal = input.getStringOr("working_goal", "Ожидание");
        this.workingStep = input.getStringOr("working_step", "Осмотр");
        this.lastFailureReason = input.getStringOr("last_failure", "");
    }
}
