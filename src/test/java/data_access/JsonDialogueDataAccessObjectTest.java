package data_access;

import entity.DialogueNode;
import entity.DialogueOption;
import entity.Location;
import entity.NPC;
import entity.StatEffects;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class JsonDialogueDataAccessObjectTest {

    @Test
    void readsNpcAndItsStartNode() {
        JsonDialogueDataAccessObject dataAccess =
                new JsonDialogueDataAccessObject("test_dialogues.json");

        NPC npc = dataAccess.getNpc("test_npc");

        assertNotNull(npc);
        assertEquals("test_npc", npc.getId());
        assertEquals("Test Person", npc.getName());
        assertEquals("hello", npc.getStartNodeId());
        assertEquals("Hello there.", npc.getStartNode().getText());
        assertEquals(3, npc.getStartNode().getOptions().size());
    }

    @Test
    void readsOptionTextMessageAndStatChanges() {
        JsonDialogueDataAccessObject dataAccess =
                new JsonDialogueDataAccessObject("test_dialogues.json");

        DialogueOption option = dataAccess.getNpc("test_npc").getStartNode().getOption("all_stats");

        assertEquals("Change every stat", option.getText());
        assertEquals("Everything changed.", option.getOutcome().getMessage());
        StatEffects effects = option.getOutcome().getEffects();
        assertEquals(-5, effects.getEnergyDelta());
        assertEquals(10, effects.getSanityDelta());
        assertEquals(3, effects.getAcademicDelta());
        assertEquals(-2, effects.getMoneyDelta());
    }

    @Test
    void statChangesAndMessageLeftOutOfTheFileDefaultToNothing() {
        JsonDialogueDataAccessObject dataAccess =
                new JsonDialogueDataAccessObject("test_dialogues.json");

        DialogueOption option = dataAccess.getNpc("test_npc").getStartNode().getOption("no_stats");

        assertEquals("", option.getOutcome().getMessage());
        StatEffects effects = option.getOutcome().getEffects();
        assertEquals(0, effects.getEnergyDelta());
        assertEquals(0, effects.getSanityDelta());
        assertEquals(0, effects.getAcademicDelta());
        assertEquals(0, effects.getMoneyDelta());
        assertEquals(0, option.getOutcome().getItemsGained().size());
    }

    @Test
    void readsThePersonaAndDefaultsToEmptyWhenItIsLeftOut() {
        JsonDialogueDataAccessObject dataAccess =
                new JsonDialogueDataAccessObject("test_dialogues.json");

        assertEquals("Speaks only in test data.", dataAccess.getNpc("test_npc").getPersona());
        assertEquals("", dataAccess.getNpc("second_npc").getPersona());
    }

    @Test
    void optionThatEndsTheConversationUsesOneTimeBlock() {
        JsonDialogueDataAccessObject dataAccess =
                new JsonDialogueDataAccessObject("test_dialogues.json");

        DialogueOption option = dataAccess.getNpc("test_npc").getStartNode().getOption("all_stats");

        assertFalse(option.leadsToAnotherNode());
        assertEquals(1, option.getOutcome().getTimeBlocksUsed());
    }

    @Test
    void optionWithNextNodeIdLeadsThereAndUsesNoTime() {
        JsonDialogueDataAccessObject dataAccess =
                new JsonDialogueDataAccessObject("test_dialogues.json");

        NPC npc = dataAccess.getNpc("test_npc");
        DialogueOption option = npc.getStartNode().getOption("ask_more");

        assertTrue(option.leadsToAnotherNode());
        assertEquals("more", option.getNextNodeId());
        assertEquals("Here is more.", npc.getNode("more").getText());
        // Only the end of a conversation costs a time block.
        assertEquals(0, option.getOutcome().getTimeBlocksUsed());
    }

    @Test
    void readsTheItemsAnOptionGives() {
        JsonDialogueDataAccessObject dataAccess =
                new JsonDialogueDataAccessObject("test_dialogues.json");

        DialogueOption option = dataAccess.getNpc("test_npc").getNode("more").getOption("take_gifts");

        List<String> items = option.getOutcome().getItemsGained();
        assertEquals(2, items.size());
        assertEquals("coffee", items.get(0));
        assertEquals("earplugs", items.get(1));
    }

    @Test
    void readsEveryNpcInTheFile() {
        JsonDialogueDataAccessObject dataAccess =
                new JsonDialogueDataAccessObject("test_dialogues.json");

        assertEquals("Second Person", dataAccess.getNpc("second_npc").getName());
    }

    @Test
    void unknownNpcIdGivesNull() {
        JsonDialogueDataAccessObject dataAccess =
                new JsonDialogueDataAccessObject("test_dialogues.json");

        assertNull(dataAccess.getNpc("nobody"));
    }

    @Test
    void missingFileThrowsAnExceptionThatNamesTheFile() {
        try {
            new JsonDialogueDataAccessObject("no_such_file.json");
            fail("Expected an exception because the file does not exist.");
        } catch (RuntimeException e) {
            assertTrue(e.getMessage().contains("no_such_file.json"));
        }
    }

    // ---------- the real files the game ships with ----------
    //
    // These tests read dialogues.json and locations.json themselves, so a
    // typo in the content is caught here instead of by a player.

    @Test
    void realDialogueFileHasTheShawarmaLadyAndTheStressedTa() {
        JsonDialogueDataAccessObject dataAccess =
                new JsonDialogueDataAccessObject("dialogues.json");

        NPC shawarmaLady = dataAccess.getNpc("shawarma_lady");
        assertNotNull(shawarmaLady);
        assertEquals("Shawarma Lady", shawarmaLady.getName());

        NPC stressedTa = dataAccess.getNpc("stressed_ta");
        assertNotNull(stressedTa);
        assertEquals("Stressed TA", stressedTa.getName());
    }

    @Test
    void realCharactersHaveAPersonaForTheLlm() {
        JsonDialogueDataAccessObject dataAccess = new JsonDialogueDataAccessObject("dialogues.json");

        assertTrue(dataAccess.getNpc("shawarma_lady").getPersona().length() > 0);
        assertTrue(dataAccess.getNpc("stressed_ta").getPersona().length() > 0);
    }

    @Test
    void everyCharacterOnTheMapHasAConversation() {
        JsonDialogueDataAccessObject dialogues = new JsonDialogueDataAccessObject("dialogues.json");
        JsonLocationDataAccessObject locations = new JsonLocationDataAccessObject("locations.json");

        List<Location> allLocations = locations.getAllLocations();
        for (int i = 0; i < allLocations.size(); i++) {
            List<String> npcIds = allLocations.get(i).getNpcIds();
            for (int j = 0; j < npcIds.size(); j++) {
                String npcId = npcIds.get(j);
                assertNotNull(dialogues.getNpc(npcId),
                        npcId + " is at " + allLocations.get(i).getName()
                                + " in locations.json but is missing from dialogues.json");
            }
        }
    }

    @Test
    void realConversationsStartSomewhereAndNeverLeadToAMissingNode() {
        JsonDialogueDataAccessObject dataAccess = new JsonDialogueDataAccessObject("dialogues.json");
        String[] npcIds = {"shawarma_lady", "stressed_ta"};

        for (int n = 0; n < npcIds.length; n++) {
            NPC npc = dataAccess.getNpc(npcIds[n]);
            assertNotNull(npc.getStartNode(), npc.getName() + " has no start node");

            List<DialogueNode> nodes = npc.getNodes();
            for (int i = 0; i < nodes.size(); i++) {
                List<DialogueOption> options = nodes.get(i).getOptions();
                assertTrue(options.size() > 0,
                        npc.getName() + ": node " + nodes.get(i).getId() + " has no options");
                for (int j = 0; j < options.size(); j++) {
                    DialogueOption option = options.get(j);
                    if (option.leadsToAnotherNode()) {
                        assertNotNull(npc.getNode(option.getNextNodeId()),
                                npc.getName() + ": option " + option.getId()
                                        + " leads to a node that does not exist");
                    }
                }
            }
        }
    }

    @Test
    void realConversationsBranch() {
        // Story 7: each character has a small branching conversation, so
        // at least one option at the start must lead to another node.
        JsonDialogueDataAccessObject dataAccess = new JsonDialogueDataAccessObject("dialogues.json");
        String[] npcIds = {"shawarma_lady", "stressed_ta"};

        for (int n = 0; n < npcIds.length; n++) {
            NPC npc = dataAccess.getNpc(npcIds[n]);
            boolean branches = false;
            List<DialogueOption> options = npc.getStartNode().getOptions();
            for (int i = 0; i < options.size(); i++) {
                if (options.get(i).leadsToAnotherNode()) {
                    branches = true;
                }
            }
            assertTrue(branches, npc.getName() + " should have a branching conversation");
        }
    }

    @Test
    void atLeastOneRealResponseGivesThePlayerAnItem() {
        JsonDialogueDataAccessObject dataAccess = new JsonDialogueDataAccessObject("dialogues.json");
        String[] npcIds = {"shawarma_lady", "stressed_ta"};

        int optionsThatGiveAnItem = 0;
        for (int n = 0; n < npcIds.length; n++) {
            List<DialogueNode> nodes = dataAccess.getNpc(npcIds[n]).getNodes();
            for (int i = 0; i < nodes.size(); i++) {
                List<DialogueOption> options = nodes.get(i).getOptions();
                for (int j = 0; j < options.size(); j++) {
                    if (options.get(j).getOutcome().getItemsGained().size() > 0) {
                        optionsThatGiveAnItem = optionsThatGiveAnItem + 1;
                    }
                }
            }
        }
        assertTrue(optionsThatGiveAnItem > 0);
    }
}
