package data_access;

import use_case.talk_to_npc.NpcDialogueGeneratorInterface;
import use_case.talk_to_npc.NpcDialogueRequest;

/**
 * The simplest dialogue generator: it says the scripted line from
 * dialogues.json, word for word.
 *
 * It needs no key and no internet and it cannot fail, which makes it the
 * safety net behind the LLM. It is also the generator the game uses when
 * no API key has been set up at all.
 */
public class ScriptedNpcDialogueGenerator implements NpcDialogueGeneratorInterface {

    @Override
    public String generate(NpcDialogueRequest request) {
        return request.getScriptedLine();
    }
}
