package entity;

import java.util.ArrayList;
import java.util.List;

/**
 * A character the player can talk to, like the Shawarma Lady.
 *
 * An NPC owns its conversation: a list of dialogue nodes, and the id of
 * the node the conversation starts at. An option in one node can lead to
 * another node, which is how a conversation branches.
 *
 * Where a character stands is not stored here. Each Location lists the
 * ids of the characters who are there (see locations.json).
 *
 * The persona is a short description of who the character is and how
 * they talk. The game rules never look at it. It is only handed to the
 * LLM so it can write the character's lines in the right voice.
 */
public class NPC {

    private final String id;
    private final String name;
    private final String persona;
    private final String startNodeId;
    private final List<DialogueNode> nodes;

    /** A character with no persona written for them yet. */
    public NPC(String id, String name, String startNodeId, List<DialogueNode> nodes) {
        this(id, name, "", startNodeId, nodes);
    }

    public NPC(String id, String name, String persona, String startNodeId, List<DialogueNode> nodes) {
        this.id = id;
        this.name = name;
        this.persona = persona;
        this.startNodeId = startNodeId;
        this.nodes = new ArrayList<DialogueNode>(nodes);
    }

    public String getId() {
        return id;
    }

    /** The name shown to the player, e.g. "Shawarma Lady". */
    public String getName() {
        return name;
    }

    /** Who the character is and how they talk, or "" if nobody wrote one. */
    public String getPersona() {
        return persona;
    }

    public String getStartNodeId() {
        return startNodeId;
    }

    /**
     * Finds one of this character's dialogue nodes by its id.
     *
     * @return the node, or null if there is no node with that id
     */
    public DialogueNode getNode(String nodeId) {
        for (int i = 0; i < nodes.size(); i++) {
            DialogueNode node = nodes.get(i);
            if (node.getId().equals(nodeId)) {
                return node;
            }
        }
        return null;
    }

    /** Every node of this character's conversation. */
    public List<DialogueNode> getNodes() {
        return nodes;
    }

    /** The node every conversation with this character begins at. */
    public DialogueNode getStartNode() {
        return getNode(startNodeId);
    }
}
