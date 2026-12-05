package com.borya.skills;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoryaSkillsTest {
    @Test
    void grantsXpLevelsUpAndUnlocksNodes() {
        BoryaSkills skills = new BoryaSkills();
        assertTrue(skills.grantXp(SkillBranch.FARMING, 50));
        assertEquals(2, skills.getLevel(SkillBranch.FARMING));
        assertTrue(skills.unlock(SkillNode.FARMING_HARVEST));
        assertTrue(skills.unlock(SkillNode.FARMING_REPLANT));
        assertFalse(skills.unlock(SkillNode.FARMING_REPLANT));
    }
}
