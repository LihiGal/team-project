package data_access;

import entity.DialogueNode;
import entity.DialogueOption;
import entity.NPC;
import entity.Outcome;
import entity.StatEffects;
import org.json.JSONArray;
import org.json.JSONObject;
import use_case.talk_to_npc.DialogueDataAccessInterface;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the characters and their conversations from a JSON file in the
 * resources folder (dialogues.json).
 *
 * The whole file is read once, when this object is created. After that,
 * getNpc just looks the character up in a map. Because the conversations
 * live in a file, we can add or change them without touching any code.
 */
public class JsonDialogueDataAccessObject implements DialogueDataAccessInterface {

    private final Map<String, NPC> npcs = new HashMap<String, NPC>();

    /**
     * @param fileName the name of the JSON file in the resources folder,
     *                 e.g. "dialogues.json"
     */
    public JsonDialogueDataAccessObject(String fileName) {
        String fileText = readFile(fileName);
        JSONObject root = new JSONObject(fileText);

        JSONArray npcArray = root.getJSONArray("npcs");
        for (int i = 0; i < npcArray.length(); i++) {
            NPC npc = readNpc(npcArray.getJSONObject(i));
            npcs.put(npc.getId(), npc);
        }
    }

    @Override
    public NPC getNpc(String npcId) {
        return npcs.get(npcId);
    }

    /** Reads the whole file into one String. */
    private String readFile(String fileName) {
        InputStream stream = getClass().getClassLoader().getResourceAsStream(fileName);
        if (stream == null) {
            throw new RuntimeException("Could not find the dialogue file: " + fileName);
        }

        try {
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));
            StringBuilder text = new StringBuilder();
            String line = reader.readLine();
            while (line != null) {
                text.append(line);
                text.append("\n");
                line = reader.readLine();
            }
            reader.close();
            return text.toString();
        } catch (IOException e) {
            // The game cannot run without its conversations, so stop here
            // with a message that says which file was the problem.
            throw new RuntimeException("Could not read the dialogue file: " + fileName, e);
        }
    }

    private NPC readNpc(JSONObject npcJson) {
        List<DialogueNode> nodes = new ArrayList<DialogueNode>();
        JSONArray nodeArray = npcJson.getJSONArray("nodes");
        for (int i = 0; i < nodeArray.length(); i++) {
            nodes.add(readNode(nodeArray.getJSONObject(i)));
        }

        // The persona is optional. A character without one still works;
        // the LLM just has less to go on when writing their lines.
        return new NPC(
                npcJson.getString("id"),
                npcJson.getString("name"),
                npcJson.optString("persona", ""),
                npcJson.getString("startNodeId"),
                nodes);
    }

    private DialogueNode readNode(JSONObject nodeJson) {
        List<DialogueOption> options = new ArrayList<DialogueOption>();
        JSONArray optionArray = nodeJson.getJSONArray("options");
        for (int i = 0; i < optionArray.length(); i++) {
            options.add(readOption(optionArray.getJSONObject(i)));
        }

        return new DialogueNode(
                nodeJson.getString("id"),
                nodeJson.getString("text"),
                options);
    }

    private DialogueOption readOption(JSONObject optionJson) {
        String id = optionJson.getString("id");
        String text = optionJson.getString("text");

        // An option with a "nextNodeId" keeps the conversation going. It
        // changes nothing in the game, so it gets an empty outcome that
        // uses no time.
        if (optionJson.has("nextNodeId")) {
            Outcome nothingHappens = new Outcome.Builder().build();
            return new DialogueOption(id, text, nothingHappens, optionJson.getString("nextNodeId"));
        }

        // Every other option ends the conversation.
        // The four stat changes are optional in the file. If one is left
        // out, optInt gives us 0, which means "no change".
        StatEffects effects = new StatEffects(
                optionJson.optInt("energy", 0),
                optionJson.optInt("sanity", 0),
                optionJson.optInt("academic", 0),
                optionJson.optInt("money", 0));

        // A whole conversation costs one time block, however many nodes
        // it went through, so only the option that ends it uses one.
        Outcome.Builder builder = new Outcome.Builder()
                .effects(effects)
                .timeBlocksUsed(1)
                .message(optionJson.optString("message", ""));

        // "itemsGained" is an optional list of item ids the character
        // hands over, e.g. ["protein_bar"].
        JSONArray itemArray = optionJson.optJSONArray("itemsGained");
        if (itemArray != null) {
            for (int i = 0; i < itemArray.length(); i++) {
                builder.gainItem(itemArray.getString(i));
            }
        }

        return new DialogueOption(id, text, builder.build());
    }
}
