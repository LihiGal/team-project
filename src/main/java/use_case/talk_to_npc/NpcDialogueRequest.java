package use_case.talk_to_npc;

/**
 * Everything a dialogue generator gets to know when it writes a reply:
 * who is speaking, what is going on in the game, what the player just
 * said, and the scripted line for this moment.
 *
 * The scripted line matters twice. It is what gets shown when the LLM is
 * not available, and it tells the LLM what actually happens (the price,
 * whether the character helps, what they hand over) so its version says
 * the same thing in the character's own voice.
 */
public class NpcDialogueRequest {

    private final String npcName;
    private final String persona;
    private final String weather;
    private final String playerSummary;
    private final String playerChoice;
    private final String scriptedLine;

    public NpcDialogueRequest(String npcName, String persona, String weather,
                              String playerSummary, String playerChoice, String scriptedLine) {
        this.npcName = npcName;
        this.persona = persona;
        this.weather = weather;
        this.playerSummary = playerSummary;
        this.playerChoice = playerChoice;
        this.scriptedLine = scriptedLine;
    }

    public String getNpcName() {
        return npcName;
    }

    /** Who the character is and how they talk. */
    public String getPersona() {
        return persona;
    }

    /** Today's weather in words, or "unknown". */
    public String getWeather() {
        return weather;
    }

    /** The day and the player's stats in one line, e.g. "Day 2 of 7. Energy 60 out of 100, ...". */
    public String getPlayerSummary() {
        return playerSummary;
    }

    /** The words on the response button the player pressed. */
    public String getPlayerChoice() {
        return playerChoice;
    }

    /** The line from dialogues.json for this moment. */
    public String getScriptedLine() {
        return scriptedLine;
    }
}
