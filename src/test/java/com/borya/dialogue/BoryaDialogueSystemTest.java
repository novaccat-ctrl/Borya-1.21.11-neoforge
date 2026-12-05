package com.borya.dialogue;

import com.borya.ai.decision.BoryaState;
import com.borya.relationships.RelationshipTier;
import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BoryaDialogueSystemTest {
    @Test
    void avoidsImmediateRepeats() {
        BoryaDialogueSystem dlg = new BoryaDialogueSystem();
        DialogueContext ctx = new DialogueContext(
                DialogueContext.Situation.RETURNING_HOME,
                BoryaState.RETURNING_HOME,
                true, true, "minecraft:plains",
                RelationshipTier.TRUSTED_FRIEND, ""
        );
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 3; i++) {
            seen.add(dlg.generateLine(ctx));
        }
        assertTrue(seen.size() >= 2);
    }
}
