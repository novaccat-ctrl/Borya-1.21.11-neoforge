package com.borya.dialogue;

import com.borya.dialogue.BoryaChatParser.ChatIntent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BoryaChatParserTest {

    @Test
    void recognizesAddressedRussianCommands() {
        assertEquals(ChatIntent.FOLLOW, BoryaChatParser.parse("Боря, пошли за мной!", false));
        assertEquals(ChatIntent.WAIT, BoryaChatParser.parse("Борис, жди здесь.", false));
        assertEquals(ChatIntent.GO_HOME, BoryaChatParser.parse("кот иди домой", false));
        assertEquals(ChatIntent.CHOP_WOOD, BoryaChatParser.parse("Боря наруби дров пожалуйста", false));
        assertEquals(ChatIntent.ASK_HUNGER, BoryaChatParser.parse("Боря, ты голоден?", false));
        assertEquals(ChatIntent.PRAISE, BoryaChatParser.parse("молодец, хороший котик!", false));
    }

    @Test
    void ignoresUnrelatedChatWhenFarAway() {
        assertEquals(ChatIntent.NONE, BoryaChatParser.parse("ребята привет кто в незер?", false));
        assertEquals(ChatIntent.FOLLOW, BoryaChatParser.parse("пошли", true));
    }
}
