package use_case.talk_to_npc;

import entity.DialogueNode;
import entity.DialogueOption;
import entity.GameState;
import entity.GameStatus;
import entity.Location;
import entity.NPC;
import entity.Player;
import use_case.GameStateDataAccessInterface;
import use_case.AutoSave;
import use_case.GamePersistenceException;
import use_case.LocationDataAccessInterface;

import java.util.ArrayList;
import java.util.List;

/**
 * The rules for talking to a character.
 *
 * You can only talk to someone who is at the building you are in.
 * Starting a conversation, and picking a response that leads to more
 * conversation, only look things up. Picking a response that ends the
 * conversation is the part that changes the game: the response's Outcome
 * is handed to GameState.apply(), which is the one place where stats
 * change and where the time block is used up.
 */
public class TalkToNpcInteractor implements TalkToNpcInputBoundary {

    private final GameStateDataAccessInterface gameStateDataAccess;
    private final DialogueDataAccessInterface dialogueDataAccess;
    private final LocationDataAccessInterface locationDataAccess;
    private final TalkToNpcOutputBoundary presenter;
    private final AutoSave autoSave;

    public TalkToNpcInteractor(GameStateDataAccessInterface gameStateDataAccess,
                               DialogueDataAccessInterface dialogueDataAccess,
                               LocationDataAccessInterface locationDataAccess,
                               TalkToNpcOutputBoundary presenter) {
        this(gameStateDataAccess, dialogueDataAccess, locationDataAccess, presenter, null);
    }

    /** @param autoSave saves the game when a conversation ends the day or the game; may be null in tests */
    public TalkToNpcInteractor(GameStateDataAccessInterface gameStateDataAccess,
                               DialogueDataAccessInterface dialogueDataAccess,
                               LocationDataAccessInterface locationDataAccess,
                               TalkToNpcOutputBoundary presenter, AutoSave autoSave) {
        this.gameStateDataAccess = gameStateDataAccess;
        this.dialogueDataAccess = dialogueDataAccess;
        this.locationDataAccess = locationDataAccess;
        this.presenter = presenter;
        this.autoSave = autoSave;
    }

    @Override
    public void lookAround() {
        List<String> npcIds = new ArrayList<String>();
        List<String> npcNames = new ArrayList<String>();

        // With no game, or a game that is over, there is nobody to talk
        // to, so the lists just stay empty.
        GameState gameState = gameStateDataAccess.getGameState();
        if (findProblemWithGame(gameState) == null) {
            Location location = locationDataAccess.getLocation(gameState.getCurrentLocationId());
            if (location != null) {
                List<String> idsHere = location.getNpcIds();
                for (int i = 0; i < idsHere.size(); i++) {
                    // Skip anyone the map mentions but who has no conversation.
                    NPC npc = dialogueDataAccess.getNpc(idsHere.get(i));
                    if (npc != null) {
                        npcIds.add(npc.getId());
                        npcNames.add(npc.getName());
                    }
                }
            }
        }

        presenter.prepareNpcsHereView(new NpcsHereOutputData(npcIds, npcNames));
    }

    @Override
    public void start(StartTalkInputData inputData) {
        GameState gameState = gameStateDataAccess.getGameState();
        String problem = findProblemWithGame(gameState);
        if (problem != null) {
            presenter.prepareFailView(problem);
            return;
        }

        // A conversation costs one time block, so there has to be one left.
        if (gameState.getRemainingTimeBlocks() <= 0) {
            presenter.prepareFailView("You have no time left today. End the day to rest.");
            return;
        }

        NPC npc = dialogueDataAccess.getNpc(inputData.getNpcId());
        if (npc == null) {
            presenter.prepareFailView("There is nobody here to talk to.");
            return;
        }

        if (!isAtPlayersLocation(npc, gameState)) {
            presenter.prepareFailView(npc.getName() + " is not here. You will have to walk to them.");
            return;
        }

        DialogueNode node = npc.getStartNode();
        if (node == null) {
            presenter.prepareFailView(npc.getName() + " has nothing to say right now.");
            return;
        }

        presenter.prepareDialogueView(makeDialogueData(npc, node));
    }

    @Override
    public void choose(ChooseOptionInputData inputData) {
        GameState gameState = gameStateDataAccess.getGameState();
        String problem = findProblemWithGame(gameState);
        if (problem != null) {
            presenter.prepareFailView(problem);
            return;
        }

        NPC npc = dialogueDataAccess.getNpc(inputData.getNpcId());
        if (npc == null) {
            presenter.prepareFailView("There is nobody here to talk to.");
            return;
        }

        if (!isAtPlayersLocation(npc, gameState)) {
            presenter.prepareFailView(npc.getName() + " is not here. You will have to walk to them.");
            return;
        }

        DialogueNode node = npc.getNode(inputData.getNodeId());
        if (node == null) {
            presenter.prepareFailView(npc.getName() + " has lost track of the conversation.");
            return;
        }

        DialogueOption option = node.getOption(inputData.getOptionId());
        if (option == null) {
            presenter.prepareFailView("That is not something you can say here.");
            return;
        }

        // Some responses just keep the conversation going. Nothing in the
        // game changes; we only show what the character says next.
        if (option.leadsToAnotherNode()) {
            DialogueNode nextNode = npc.getNode(option.getNextNodeId());
            if (nextNode == null) {
                presenter.prepareFailView(npc.getName() + " has lost track of the conversation.");
                return;
            }
            presenter.prepareDialogueView(makeDialogueData(npc, nextNode));
            return;
        }

        // A response that costs money (like buying food) needs the player
        // to actually have that money. Without this check the price would
        // just be capped at whatever they have, and the food would be free.
        int cost = -option.getOutcome().getEffects().getMoneyDelta();
        int money = gameState.getPlayer().getMoney();
        if (cost > money) {
            presenter.prepareFailView("You cannot afford that. It costs $" + cost
                    + " and you only have $" + money + ".");
            return;
        }

        // Do not consume the conversation's time block or claim a reward that
        // cannot fit. Item capacity is enforced here before applying the full
        // outcome, so a full inventory never silently loses an NPC reward.
        if (!gameState.getInventory().canAddAll(option.getOutcome().getItemsGained())) {
            presenter.prepareFailView("Your inventory is full. Make room before accepting that item.");
            return;
        }

        // This is where the game actually changes.
        int previousDay = gameState.getDay();
        GameStatus status = gameState.apply(option.getOutcome());
        gameStateDataAccess.saveGameState(gameState);

        // Autosave whenever the day moved on or the game just finished. A loss
        // in the middle of a day must be saved too, or loading the run would
        // bring back a game the player has already lost.
        boolean dayEnded = gameState.getDay() != previousDay;
        boolean gameFinished = status != GameStatus.IN_PROGRESS;

        String autoSaveError = null;

        if ((dayEnded || gameFinished) && autoSave != null) {
            try {
                autoSave.save(gameState);
            } catch (GamePersistenceException e) {
                autoSaveError = "Autosave failed. Please save manually.";
            }
        }

        Player player = gameState.getPlayer();
        ChooseOptionOutputData outputData = new ChooseOptionOutputData(
                option.getOutcome().getMessage(),
                player.getEnergy(),
                player.getSanity(),
                player.getAcademicSurvival(),
                player.getMoney(),
                gameState.getDay(),
                gameState.getRemainingTimeBlocks(),
                gameState.getCurrentLocationId(),
                status,
                dayEnded);
        presenter.prepareResultView(outputData);

        if (autoSaveError != null) {
            presenter.prepareFailView(autoSaveError);
        }
    }

    @Override
    public void leave() {
        presenter.prepareGameView();
    }

    /**
     * Checks that there is a game and that it is still being played.
     *
     * @return a message for the player if they cannot talk right now,
     *         or null if everything is fine
     */
    private String findProblemWithGame(GameState gameState) {
        if (gameState == null) {
            return "Start a new game before talking to anyone.";
        }
        if (gameState.getStatus() == GameStatus.LOST || gameState.getStatus() == GameStatus.WON) {
            return "This game is over. Start a new game to keep playing.";
        }
        return null;
    }

    /**
     * Checks that the character is at the building the player is in.
     * Each location lists the ids of the characters who are there.
     */
    private boolean isAtPlayersLocation(NPC npc, GameState gameState) {
        Location location = locationDataAccess.getLocation(gameState.getCurrentLocationId());
        if (location == null) {
            return false;
        }
        return location.getNpcIds().contains(npc.getId());
    }

    /**
     * Packs up one step of a conversation for the presenter: what the
     * character says at this node and the responses the player can pick.
     */
    private StartTalkOutputData makeDialogueData(NPC npc, DialogueNode node) {
        // Split the options into two lists of plain Strings for the presenter.
        List<String> optionIds = new ArrayList<String>();
        List<String> optionTexts = new ArrayList<String>();
        List<DialogueOption> options = node.getOptions();
        for (int i = 0; i < options.size(); i++) {
            optionIds.add(options.get(i).getId());
            optionTexts.add(options.get(i).getText());
        }

        return new StartTalkOutputData(
                npc.getId(), npc.getName(), node.getId(), node.getText(),
                optionIds, optionTexts);
    }
}
