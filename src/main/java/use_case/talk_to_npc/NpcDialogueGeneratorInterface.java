package use_case.talk_to_npc;

/**
 * Writes what a character says back to the player.
 *
 * The talk use case owns this interface and does not care who is behind
 * it: an LLM, the scripted lines from dialogues.json, or a fake in a
 * test. That is what lets the game run with no API key and no internet.
 *
 * The generator only chooses the WORDS. What the response does to the
 * player (stats, items, time) was already decided by the dialogue tree.
 */
public interface NpcDialogueGeneratorInterface {

    /**
     * Writes the character's reply for one moment in a conversation.
     *
     * @return the line to show the player
     * @throws NpcDialogueException if this generator could not come up
     *         with a usable line (for example, the LLM did not answer)
     */
    String generate(NpcDialogueRequest request);
}
