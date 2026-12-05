package use_case.talk_to_npc;

/**
 * Thrown by a dialogue generator that could not produce a usable line:
 * the LLM was unreachable, too slow, refused, or sent back something
 * that was not a proper reply.
 *
 * It is never shown to the player. The FallbackNpcDialogueGenerator
 * catches it and uses the scripted line instead.
 */
public class NpcDialogueException extends RuntimeException {

    public NpcDialogueException(String message) {
        super(message);
    }

    public NpcDialogueException(String message, Throwable cause) {
        super(message, cause);
    }
}
