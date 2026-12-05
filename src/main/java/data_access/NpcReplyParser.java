package data_access;

import org.json.JSONException;
import org.json.JSONObject;
import use_case.talk_to_npc.NpcDialogueException;

/**
 * Checks what the LLM sent back before any of it reaches the player.
 *
 * The LLM is asked for a JSON object like {"reply": "Next! No discounts,
 * kid."}. This class pulls the line out and makes sure it is something
 * we are happy to show: it has to be there, it cannot be empty, and it
 * cannot be longer than 40 words. Anything else is thrown out, and the
 * fallback generator shows the scripted line instead.
 */
public class NpcReplyParser {

    /** The longest reply we will show, in words. */
    public static final int MAX_WORDS = 40;

    /**
     * @param json the text the LLM answered with
     * @return the character's line, with spaces trimmed off both ends
     * @throws NpcDialogueException if the text is not the JSON we asked
     *         for, or the line in it is empty or too long
     */
    public static String parse(String json) {
        if (json == null) {
            throw new NpcDialogueException("the LLM sent back nothing");
        }

        String reply;
        try {
            JSONObject root = new JSONObject(json);
            reply = root.getString("reply");
        } catch (JSONException e) {
            throw new NpcDialogueException("the LLM's answer was not the JSON we asked for", e);
        }

        reply = reply.trim();
        if (reply.isEmpty()) {
            throw new NpcDialogueException("the LLM's reply was empty");
        }

        int words = countWords(reply);
        if (words > MAX_WORDS) {
            throw new NpcDialogueException("the LLM's reply was " + words
                    + " words long, and the limit is " + MAX_WORDS);
        }
        return reply;
    }

    /** Counts the words in a line. Words are whatever is separated by spaces. */
    static int countWords(String text) {
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            return 0;
        }
        // "\\s+" means "one or more spaces, tabs or line breaks".
        return trimmed.split("\\s+").length;
    }
}
