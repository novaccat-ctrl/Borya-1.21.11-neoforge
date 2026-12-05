package com.borya.memory;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoryaMemoryTest {
    @Test
    void episodicPrunesLowImportanceEntriesFirst() {
        BoryaMemory mem = new BoryaMemory();
        mem.addEpisode(10L, "test", "Важное воспоминание", BlockPos.ZERO, 5);
        for (int i = 0; i < BoryaMemory.MAX_EPISODIC_ENTRIES + 15; i++) {
            mem.addEpisode(100L + i * 300L, "noise", "Мелочь " + i, new BlockPos(i, 64, 0), 1);
        }
        assertEquals(BoryaMemory.MAX_EPISODIC_ENTRIES, mem.getEpisodicCount());
        boolean importantPreserved = mem.getRecentEpisodes(BoryaMemory.MAX_EPISODIC_ENTRIES)
                .stream()
                .anyMatch(e -> "Важное воспоминание".equals(e.summary()));
        assertTrue(importantPreserved);
    }

    @Test
    void learningAdjustsFoodAndDangerWeights() {
        BoryaLearning learning = new BoryaLearning();
        learning.reinforceFoodGift("minecraft:bread");
        assertTrue(learning.getFoodPreference("minecraft:bread") > 1.0D);
        BlockPos dangerPos = new BlockPos(32, 64, 32);
        learning.recordDangerAt(dangerPos);
        assertTrue(learning.getRegionRisk(dangerPos) > 0.0D);
    }
}
