package data_access;

import org.junit.jupiter.api.Test;
import use_case.talk_to_npc.NpcDialogueException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

class NpcReplyParserTest {

    /** Builds a line with exactly this many words: "word word word ...". */
    private String lineWithWords(int count) {
        String line = "";
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                line = line + " ";
            }
            line = line + "word";
        }
        return line;
    }

    /** Checks that parsing this text is refused. */
    private void assertRejected(String json) {
        try {
            NpcReplyParser.parse(json);
            fail("Expected the parser to reject: " + json);
        } catch (NpcDialogueException e) {
            // This is what we want.
        }
    }

    @Test
    void readsTheReplyOutOfGoodJson() {
        String reply = NpcReplyParser.parse("{\"reply\": \"Next! No discounts, kid.\"}");

        assertEquals("Next! No discounts, kid.", reply);
    }

    @Test
    void trimsSpacesAroundTheReply() {
        String reply = NpcReplyParser.parse("{\"reply\": \"   Next!  \"}");

        assertEquals("Next!", reply);
    }

    @Test
    void keepsQuotesAndPunctuationInsideTheReply() {
        String reply = NpcReplyParser.parse("{\"reply\": \"She says \\\"no\\\", twice.\"}");

        assertEquals("She says \"no\", twice.", reply);
    }

    @Test
    void acceptsAReplyOfExactlyFortyWords() {
        String forty = lineWithWords(40);

        assertEquals(forty, NpcReplyParser.parse("{\"reply\": \"" + forty + "\"}"));
    }

    @Test
    void rejectsAReplyOfFortyOneWords() {
        assertRejected("{\"reply\": \"" + lineWithWords(41) + "\"}");
    }

    @Test
    void rejectsTextThatIsNotJson() {
        assertRejected("Sure! Here is the line: Next!");
    }

    @Test
    void rejectsJsonWithoutAReplyField() {
        assertRejected("{\"line\": \"Next!\"}");
    }

    @Test
    void rejectsAReplyThatIsNotText() {
        assertRejected("{\"reply\": 42}");
    }

    @Test
    void rejectsAnEmptyReply() {
        assertRejected("{\"reply\": \"\"}");
        assertRejected("{\"reply\": \"    \"}");
    }

    @Test
    void rejectsNothingAtAll() {
        assertRejected(null);
        assertRejected("");
    }

    @Test
    void countsWordsSeparatedByAnyAmountOfSpace() {
        assertEquals(0, NpcReplyParser.countWords("   "));
        assertEquals(1, NpcReplyParser.countWords("Next!"));
        assertEquals(3, NpcReplyParser.countWords("  No   discounts,\nkid.  "));
    }
}
