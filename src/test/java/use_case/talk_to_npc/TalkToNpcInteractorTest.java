package use_case.talk_to_npc;

import entity.DialogueNode;
import entity.DialogueOption;
import entity.GameState;
import entity.GameStatus;
import entity.Location;
import entity.NPC;
import entity.Outcome;
import entity.Player;
import entity.StatEffects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.GameStateDataAccessInterface;
import use_case.AutoSave;
import use_case.LocationDataAccessInterface;
import use_case.SaveGameDataAccessInterface;
import use_case.GamePersistenceException;
import use_case.SavedGameSummary;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TalkToNpcInteractorTest {

    /** Fake game store: holds whatever game the test gives it. */
    private static class FakeGameStateDataAccess implements GameStateDataAccessInterface {
        private GameState gameState;
        private int timesSaved = 0;

        @Override
        public void saveGameState(GameState gameState) {
            this.gameState = gameState;
            timesSaved = timesSaved + 1;
        }

        @Override
        public GameState getGameState() {
            return gameState;
        }
    }

    private static class FakeSaveDao implements SaveGameDataAccessInterface {

        private GameState savedGame;
        private String savedUsername;
        private int saveCount;

        @Override
        public void save(String username, GameState game, String name) throws GamePersistenceException {
            savedUsername = username;
            savedGame = game;
            saveCount++;
        }

        @Override
        public Optional<GameState> loadLatest(String username) {
            return Optional.ofNullable(savedGame);
        }

        @Override
        public Optional<GameState> load(String username, UUID runId) {
            return Optional.ofNullable(savedGame);
        }

        @Override
        public List<SavedGameSummary> list(String username) {
            return List.of();
        }

        @Override
        public boolean delete(String username, UUID runId) {
            return false;
        }
    }

    /** Fake dialogue store: knows about exactly one character. */
    private static class FakeDialogueDataAccess implements DialogueDataAccessInterface {
        private final NPC npc;

        FakeDialogueDataAccess(NPC npc) {
            this.npc = npc;
        }

        @Override
        public NPC getNpc(String npcId) {
            if (npc.getId().equals(npcId)) {
                return npc;
            }
            return null;
        }
    }

    /**
     * Fake campus with two buildings. Everybody the tests talk to stands
     * in the Residence, which is also where a new game starts. Nobody is
     * at Robarts.
     */
    private static class FakeLocationDataAccess implements LocationDataAccessInterface {
        private final List<Location> locations = new ArrayList<Location>();

        FakeLocationDataAccess() {
            List<String> peopleAtResidence = new ArrayList<String>();
            peopleAtResidence.add("vendor");
            peopleAtResidence.add("broken");
            peopleAtResidence.add("guide");
            locations.add(new Location("residence", "Residence", "Home.", new HashSet<Integer>(),
                    false, peopleAtResidence, new ArrayList<String>()));
            locations.add(new Location("robarts", "Robarts", "Books.", new HashSet<Integer>(),
                    false, new ArrayList<String>(), new ArrayList<String>()));
        }

        @Override
        public Location getLocation(String locationId) {
            for (int i = 0; i < locations.size(); i++) {
                if (locations.get(i).getId().equals(locationId)) {
                    return locations.get(i);
                }
            }
            return null;
        }

        @Override
        public List<Location> getAllLocations() {
            return locations;
        }
    }

    /**
     * Fake dialogue generator: stands in for the LLM. It remembers every
     * request it was given and answers with whatever the test set up.
     */
    private static class FakeDialogueGenerator implements NpcDialogueGeneratorInterface {
        private final List<NpcDialogueRequest> requests = new ArrayList<NpcDialogueRequest>();
        private String reply = "A reply written by the generator.";
        private boolean fails = false;

        @Override
        public String generate(NpcDialogueRequest request) {
            requests.add(request);
            if (fails) {
                throw new NpcDialogueException("The fake LLM is down.");
            }
            return reply;
        }
    }

    /** Fake presenter: remembers what the interactor told it. */
    private static class FakePresenter implements TalkToNpcOutputBoundary {
        private NpcsHereOutputData npcsHereData;
        private StartTalkOutputData dialogueData;
        private ChooseOptionOutputData resultData;
        private String errorMessage;
        private boolean wentBackToGame = false;

        @Override
        public void prepareNpcsHereView(NpcsHereOutputData outputData) {
            npcsHereData = outputData;
        }

        @Override
        public void prepareDialogueView(StartTalkOutputData outputData) {
            dialogueData = outputData;
        }

        @Override
        public void prepareResultView(ChooseOptionOutputData outputData) {
            resultData = outputData;
        }

        @Override
        public void prepareFailView(String errorMessage) {
            this.errorMessage = errorMessage;
        }

        @Override
        public void prepareGameView() {
            wentBackToGame = true;
        }
    }

    private FakeGameStateDataAccess gameStateDataAccess;
    private FakePresenter presenter;
    private TalkToNpcInteractor interactor;
    private FakeSaveDao saveDao;
    private FakeLocationDataAccess locationDataAccess;
    private FakeDialogueDataAccess guideDataAccess;

    /**
     * Every test starts with a new game and a vendor who has one greeting
     * with two responses: a nice one (Energy -5, Sanity +10) and a rude
     * one (Sanity -10).
     */
    @BeforeEach
    void setUp() {
        Outcome niceOutcome = new Outcome.Builder()
                .effects(new StatEffects(-5, 10, 0, 0))
                .timeBlocksUsed(1)
                .message("She smiles.")
                .build();
        Outcome rudeOutcome = new Outcome.Builder()
                .effects(new StatEffects(0, -10, 0, 0))
                .timeBlocksUsed(1)
                .message("She glares.")
                .build();

        List<DialogueOption> options = new ArrayList<DialogueOption>();
        options.add(new DialogueOption("be_nice", "Be nice", niceOutcome));
        options.add(new DialogueOption("be_rude", "Be rude", rudeOutcome));

        List<DialogueNode> nodes = new ArrayList<DialogueNode>();
        nodes.add(new DialogueNode("greeting", "What'll it be?", options));
        NPC vendor = new NPC("vendor", "Vendor", "greeting", nodes);

        gameStateDataAccess = new FakeGameStateDataAccess();
        gameStateDataAccess.gameState = GameState.startNew();
        presenter = new FakePresenter();
        saveDao = new FakeSaveDao();
        AutoSave autoSave = new AutoSave(saveDao, () -> "testUser");
        locationDataAccess = new FakeLocationDataAccess();

        interactor = new TalkToNpcInteractor(
                gameStateDataAccess, new FakeDialogueDataAccess(vendor), locationDataAccess,
                presenter, autoSave);
    }

    /**
     * Swaps in a guide whose conversation branches:
     *
     *   greeting --"ask_more"--> more --"buy_snack"--> ends (Energy +20, Money -8)
     *            --"get_lost"--> a node that does not exist
     */
    private void useTheGuideWithABranchingConversation() {
        Outcome nothing = new Outcome.Builder().build();
        Outcome snackOutcome = new Outcome.Builder()
                .effects(new StatEffects(20, 0, 0, -8))
                .timeBlocksUsed(1)
                .message("You eat the snack.")
                .build();

        List<DialogueOption> greetingOptions = new ArrayList<DialogueOption>();
        greetingOptions.add(new DialogueOption("ask_more", "Ask for more", nothing, "more"));
        greetingOptions.add(new DialogueOption("get_lost", "Get lost", nothing, "missing_node"));

        List<DialogueOption> moreOptions = new ArrayList<DialogueOption>();
        moreOptions.add(new DialogueOption("buy_snack", "Buy a snack ($8)", snackOutcome));

        List<DialogueNode> nodes = new ArrayList<DialogueNode>();
        nodes.add(new DialogueNode("greeting", "Need directions?", greetingOptions));
        nodes.add(new DialogueNode("more", "There is a snack stand.", moreOptions));
        NPC guide = new NPC("guide", "Guide", "Knows every building on campus.", "greeting", nodes);
        guideDataAccess = new FakeDialogueDataAccess(guide);

        interactor = new TalkToNpcInteractor(
                gameStateDataAccess, guideDataAccess, locationDataAccess, presenter);
    }

    // ---------- lookAround ----------

    @Test
    void lookAroundFindsTheCharacterAtThePlayersBuilding() {
        // A new game starts at the Residence, where the vendor is. The
        // fake campus also lists "broken" and "guide" there, but the fake
        // dialogue store only knows the vendor, so they are left out.
        interactor.lookAround();

        NpcsHereOutputData output = presenter.npcsHereData;
        assertNotNull(output);
        assertEquals(1, output.getNpcIds().size());
        assertEquals("vendor", output.getNpcIds().get(0));
        assertEquals("Vendor", output.getNpcNames().get(0));
        assertNull(presenter.errorMessage);
    }

    @Test
    void lookAroundFindsNobodyAtAnEmptyBuilding() {
        gameStateDataAccess.gameState = new GameState(1, Player.createNew(), "robarts");

        interactor.lookAround();

        assertEquals(0, presenter.npcsHereData.getNpcIds().size());
        assertEquals(0, presenter.npcsHereData.getNpcNames().size());
    }

    @Test
    void lookAroundFindsNobodyWhenThereIsNoGameAndDoesNotComplain() {
        gameStateDataAccess.gameState = null;

        interactor.lookAround();

        assertEquals(0, presenter.npcsHereData.getNpcIds().size());
        // This runs by itself in the background, so it must never pop up an error.
        assertNull(presenter.errorMessage);
    }

    @Test
    void lookAroundFindsNobodyOnceTheGameIsLost() {
        GameState lostGame = new GameState(1, new Player(5, 50, 50, 50), "residence");
        lostGame.apply(new Outcome.Builder().effects(new StatEffects(-5, 0, 0, 0)).build());
        gameStateDataAccess.gameState = lostGame;

        interactor.lookAround();

        assertEquals(0, presenter.npcsHereData.getNpcIds().size());
        assertNull(presenter.errorMessage);
    }

    @Test
    void lookAroundFindsNobodyWhenThePlayerIsSomewhereThatIsNotOnTheMap() {
        gameStateDataAccess.gameState = new GameState(1, Player.createNew(), "the_moon");

        interactor.lookAround();

        assertEquals(0, presenter.npcsHereData.getNpcIds().size());
    }

    @Test
    void lookAroundDoesNotChangeTheGame() {
        interactor.lookAround();

        GameState game = gameStateDataAccess.getGameState();
        assertEquals(100, game.getPlayer().getEnergy());
        assertEquals(3, game.getRemainingTimeBlocks());
        assertEquals(0, gameStateDataAccess.timesSaved);
    }

    // ---------- start ----------

    @Test
    void startShowsTheGreetingAndBothResponses() {
        interactor.start(new StartTalkInputData("vendor"));

        StartTalkOutputData output = presenter.dialogueData;
        assertNotNull(output);
        assertEquals("vendor", output.getNpcId());
        assertEquals("Vendor", output.getNpcName());
        assertEquals("greeting", output.getNodeId());
        assertEquals("What'll it be?", output.getText());
        assertEquals(2, output.getOptionIds().size());
        assertEquals("be_nice", output.getOptionIds().get(0));
        assertEquals("Be nice", output.getOptionTexts().get(0));
        assertEquals("be_rude", output.getOptionIds().get(1));
        assertEquals("Be rude", output.getOptionTexts().get(1));
        assertNull(presenter.errorMessage);
    }

    @Test
    void startDoesNotChangeAnyStats() {
        interactor.start(new StartTalkInputData("vendor"));

        Player player = gameStateDataAccess.getGameState().getPlayer();
        assertEquals(100, player.getEnergy());
        assertEquals(100, player.getSanity());
        assertEquals(50, player.getAcademicSurvival());
        assertEquals(50, player.getMoney());
    }

    @Test
    void startFailsWhenThereIsNoGame() {
        gameStateDataAccess.gameState = null;

        interactor.start(new StartTalkInputData("vendor"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.dialogueData);
    }

    @Test
    void startFailsWhenTheGameIsAlreadyLost() {
        // Energy starts at 5, and losing 5 makes it 0, which loses the game.
        GameState lostGame = new GameState(1, new Player(5, 50, 50, 50), "residence");
        lostGame.apply(new Outcome.Builder().effects(new StatEffects(-5, 0, 0, 0)).build());
        gameStateDataAccess.gameState = lostGame;

        interactor.start(new StartTalkInputData("vendor"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.dialogueData);
    }

    @Test
    void startFailsForACharacterThatDoesNotExist() {
        interactor.start(new StartTalkInputData("nobody"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.dialogueData);
    }

    @Test
    void startFailsWhenTheCharacterHasNoStartNode() {
        NPC brokenNpc = new NPC("broken", "Broken", "missing_node", new ArrayList<DialogueNode>());
        interactor = new TalkToNpcInteractor(
                gameStateDataAccess, new FakeDialogueDataAccess(brokenNpc), locationDataAccess, presenter);

        interactor.start(new StartTalkInputData("broken"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.dialogueData);
    }

    @Test
    void startFailsWhenTheCharacterIsAtAnotherBuilding() {
        // The vendor is at the Residence, but the player is at Robarts.
        gameStateDataAccess.gameState = new GameState(1, Player.createNew(), "robarts");

        interactor.start(new StartTalkInputData("vendor"));

        assertNotNull(presenter.errorMessage);
        assertTrue(presenter.errorMessage.contains("Vendor"));
        assertNull(presenter.dialogueData);
    }

    @Test
    void startFailsWhenThePlayerIsSomewhereThatIsNotOnTheMap() {
        gameStateDataAccess.gameState = new GameState(1, Player.createNew(), "the_moon");

        interactor.start(new StartTalkInputData("vendor"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.dialogueData);
    }

    @Test
    void startFailsWhenThereAreNoTimeBlocksLeft() {
        gameStateDataAccess.gameState = new GameState(UUID.randomUUID(), 1, Player.createNew(),
                "residence", GameStatus.IN_PROGRESS, 0);

        interactor.start(new StartTalkInputData("vendor"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.dialogueData);
    }

    // ---------- choose ----------

    @Test
    void chooseAppliesTheStatChangeToTheGame() {
        interactor.choose(new ChooseOptionInputData("vendor", "greeting", "be_nice"));

        Player player = gameStateDataAccess.getGameState().getPlayer();
        assertEquals(95, player.getEnergy());
        assertEquals(100, player.getSanity());   // 100 + 10 is capped at 100
        assertEquals(50, player.getAcademicSurvival());
        assertEquals(50, player.getMoney());
    }

    @Test
    void chooseTellsThePresenterTheMessageAndTheNewStats() {
        interactor.choose(new ChooseOptionInputData("vendor", "greeting", "be_rude"));

        ChooseOptionOutputData output = presenter.resultData;
        assertNotNull(output);
        assertEquals("She glares.", output.getMessage());
        assertEquals(100, output.getEnergy());
        assertEquals(90, output.getSanity());
        assertEquals(50, output.getAcademicSurvival());
        assertEquals(50, output.getMoney());
        assertFalse(output.isGameOver());
        assertNull(presenter.errorMessage);
    }

    @Test
    void chooseSavesTheChangedGame() {
        GameState gameBefore = gameStateDataAccess.getGameState();

        interactor.choose(new ChooseOptionInputData("vendor", "greeting", "be_nice"));

        assertEquals(1, gameStateDataAccess.timesSaved);
        assertSame(gameBefore, gameStateDataAccess.getGameState());
    }

    @Test
    void chooseReportsGameOverWhenAStatHitsZero() {
        // Sanity starts at 10, and the rude response costs exactly 10.
        gameStateDataAccess.gameState = new GameState(1, new Player(50, 10, 50, 50), "residence");

        interactor.choose(new ChooseOptionInputData("vendor", "greeting", "be_rude"));

        assertTrue(presenter.resultData.isGameOver());
        assertEquals(0, presenter.resultData.getSanity());
        assertEquals(GameStatus.LOST, gameStateDataAccess.getGameState().getStatus());
    }

    @Test
    void chooseFailsWhenThereIsNoGame() {
        gameStateDataAccess.gameState = null;

        interactor.choose(new ChooseOptionInputData("vendor", "greeting", "be_nice"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.resultData);
    }

    @Test
    void chooseFailsWhenTheGameIsAlreadyLost() {
        GameState lostGame = new GameState(1, new Player(5, 50, 50, 50), "residence");
        lostGame.apply(new Outcome.Builder().effects(new StatEffects(-5, 0, 0, 0)).build());
        gameStateDataAccess.gameState = lostGame;

        interactor.choose(new ChooseOptionInputData("vendor", "greeting", "be_nice"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.resultData);
    }

    @Test
    void chooseFailsForACharacterThatDoesNotExist() {
        interactor.choose(new ChooseOptionInputData("nobody", "greeting", "be_nice"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.resultData);
    }

    @Test
    void chooseFailsForANodeThatDoesNotExist() {
        interactor.choose(new ChooseOptionInputData("vendor", "missing_node", "be_nice"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.resultData);
    }

    @Test
    void chooseFailsForAnOptionThatDoesNotExistAndChangesNothing() {
        interactor.choose(new ChooseOptionInputData("vendor", "greeting", "sing_a_song"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.resultData);
        assertEquals(100, gameStateDataAccess.getGameState().getPlayer().getEnergy());
        assertEquals(100, gameStateDataAccess.getGameState().getPlayer().getSanity());
        assertEquals(0, gameStateDataAccess.timesSaved);
    }

    @Test
    void chooseFailsWhenTheCharacterIsAtAnotherBuilding() {
        gameStateDataAccess.gameState = new GameState(1, Player.createNew(), "robarts");

        interactor.choose(new ChooseOptionInputData("vendor", "greeting", "be_nice"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.resultData);
        assertEquals(100, gameStateDataAccess.getGameState().getPlayer().getEnergy());
    }

    // ---------- choose, in a conversation that branches ----------

    @Test
    void chooseAnOptionThatLeadsOnShowsTheNextNode() {
        useTheGuideWithABranchingConversation();

        interactor.choose(new ChooseOptionInputData("guide", "greeting", "ask_more"));

        StartTalkOutputData output = presenter.dialogueData;
        assertNotNull(output);
        assertEquals("guide", output.getNpcId());
        assertEquals("more", output.getNodeId());
        assertEquals("There is a snack stand.", output.getText());
        assertEquals(1, output.getOptionIds().size());
        assertEquals("buy_snack", output.getOptionIds().get(0));
        assertEquals("Buy a snack ($8)", output.getOptionTexts().get(0));
        // The conversation is not over, so there is no result yet.
        assertNull(presenter.resultData);
        assertNull(presenter.errorMessage);
    }

    @Test
    void chooseAnOptionThatLeadsOnChangesNothingInTheGame() {
        useTheGuideWithABranchingConversation();

        interactor.choose(new ChooseOptionInputData("guide", "greeting", "ask_more"));

        GameState game = gameStateDataAccess.getGameState();
        assertEquals(100, game.getPlayer().getEnergy());
        assertEquals(50, game.getPlayer().getMoney());
        assertEquals(3, game.getRemainingTimeBlocks());
        assertEquals(0, gameStateDataAccess.timesSaved);
    }

    @Test
    void aWholeBranchingConversationUsesOneTimeBlock() {
        useTheGuideWithABranchingConversation();

        interactor.choose(new ChooseOptionInputData("guide", "greeting", "ask_more"));
        interactor.choose(new ChooseOptionInputData("guide", "more", "buy_snack"));

        assertNotNull(presenter.resultData);
        assertEquals("You eat the snack.", presenter.resultData.getMessage());
        assertEquals(42, presenter.resultData.getMoney());
        assertEquals(2, gameStateDataAccess.getGameState().getRemainingTimeBlocks());
    }

    @Test
    void chooseFailsWhenAnOptionLeadsToANodeThatDoesNotExist() {
        useTheGuideWithABranchingConversation();

        interactor.choose(new ChooseOptionInputData("guide", "greeting", "get_lost"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.dialogueData);
        assertNull(presenter.resultData);
    }

    // ---------- choose, when the response costs money ----------

    @Test
    void chooseFailsWhenThePlayerCannotAffordIt() {
        useTheGuideWithABranchingConversation();
        // The snack costs $8 and the player only has $5.
        gameStateDataAccess.gameState = new GameState(1, new Player(50, 50, 50, 5), "residence");

        interactor.choose(new ChooseOptionInputData("guide", "more", "buy_snack"));

        assertNotNull(presenter.errorMessage);
        assertNull(presenter.resultData);
        // Nothing was bought, so nothing changed and no time was used.
        GameState game = gameStateDataAccess.getGameState();
        assertEquals(5, game.getPlayer().getMoney());
        assertEquals(50, game.getPlayer().getEnergy());
        assertEquals(3, game.getRemainingTimeBlocks());
    }

    @Test
    void chooseWorksWhenThePlayerHasExactlyEnoughMoney() {
        useTheGuideWithABranchingConversation();
        gameStateDataAccess.gameState = new GameState(1, new Player(50, 50, 50, 8), "residence");

        interactor.choose(new ChooseOptionInputData("guide", "more", "buy_snack"));

        assertNull(presenter.errorMessage);
        assertEquals(0, presenter.resultData.getMoney());
        assertEquals(70, presenter.resultData.getEnergy());
    }

    // ---------- choose, with a dialogue generator (Story 11) ----------

    /** Rebuilds the interactor around the guide and a fake generator. */
    private FakeDialogueGenerator useTheGuideWithAGenerator() {
        useTheGuideWithABranchingConversation();
        FakeDialogueGenerator generator = new FakeDialogueGenerator();
        interactor = new TalkToNpcInteractor(gameStateDataAccess, guideDataAccess,
                locationDataAccess, presenter, null, generator);
        return generator;
    }

    @Test
    void theReplyThatEndsAConversationComesFromTheGenerator() {
        FakeDialogueGenerator generator = useTheGuideWithAGenerator();
        generator.reply = "Best snack on campus, enjoy.";

        interactor.choose(new ChooseOptionInputData("guide", "more", "buy_snack"));

        assertEquals("Best snack on campus, enjoy.", presenter.resultData.getMessage());
        // The words changed, but the outcome is still the scripted one.
        assertEquals(42, presenter.resultData.getMoney());
        assertEquals(2, gameStateDataAccess.getGameState().getRemainingTimeBlocks());
    }

    @Test
    void theReplyThatLeadsToAnotherNodeComesFromTheGenerator() {
        FakeDialogueGenerator generator = useTheGuideWithAGenerator();
        generator.reply = "Snack stand, straight ahead.";

        interactor.choose(new ChooseOptionInputData("guide", "greeting", "ask_more"));

        assertEquals("Snack stand, straight ahead.", presenter.dialogueData.getText());
        // The next node and its options are still the scripted ones.
        assertEquals("more", presenter.dialogueData.getNodeId());
        assertEquals("buy_snack", presenter.dialogueData.getOptionIds().get(0));
    }

    @Test
    void theGeneratorIsToldWhoIsSpeakingAndWhatThePlayerSaid() {
        FakeDialogueGenerator generator = useTheGuideWithAGenerator();

        interactor.choose(new ChooseOptionInputData("guide", "more", "buy_snack"));

        assertEquals(1, generator.requests.size());
        NpcDialogueRequest request = generator.requests.get(0);
        assertEquals("Guide", request.getNpcName());
        assertEquals("Knows every building on campus.", request.getPersona());
        assertEquals("Buy a snack ($8)", request.getPlayerChoice());
        assertEquals("You eat the snack.", request.getScriptedLine());
        assertEquals(TalkToNpcInteractor.WEATHER_UNKNOWN, request.getWeather());
    }

    @Test
    void theGeneratorSeesThePlayersStatsAfterTheOutcome() {
        FakeDialogueGenerator generator = useTheGuideWithAGenerator();
        gameStateDataAccess.gameState = new GameState(1, new Player(50, 60, 70, 50), "residence");

        interactor.choose(new ChooseOptionInputData("guide", "more", "buy_snack"));

        // The snack gave Energy +20 and cost $8 before the reply was written.
        assertEquals("Day 1 of 7. Energy 70 out of 100, Sanity 60 out of 100, "
                        + "Academic Survival 70 out of 100, Money $42.",
                generator.requests.get(0).getPlayerSummary());
    }

    @Test
    void theScriptedLineIsUsedWhenTheGeneratorFails() {
        FakeDialogueGenerator generator = useTheGuideWithAGenerator();
        generator.fails = true;

        interactor.choose(new ChooseOptionInputData("guide", "more", "buy_snack"));

        assertEquals("You eat the snack.", presenter.resultData.getMessage());
        assertNull(presenter.errorMessage);
        // The game still moved on as normal.
        assertEquals(42, presenter.resultData.getMoney());
    }

    @Test
    void theScriptedNodeTextIsUsedWhenTheGeneratorFails() {
        FakeDialogueGenerator generator = useTheGuideWithAGenerator();
        generator.fails = true;

        interactor.choose(new ChooseOptionInputData("guide", "greeting", "ask_more"));

        assertEquals("There is a snack stand.", presenter.dialogueData.getText());
        assertNull(presenter.errorMessage);
    }

    @Test
    void theGreetingIsAlwaysTheScriptedOne() {
        FakeDialogueGenerator generator = useTheGuideWithAGenerator();

        interactor.start(new StartTalkInputData("guide"));

        assertEquals("Need directions?", presenter.dialogueData.getText());
        assertEquals(0, generator.requests.size());
    }

    @Test
    void theGeneratorIsNotAskedWhenTheResponseIsRefused() {
        FakeDialogueGenerator generator = useTheGuideWithAGenerator();
        // Cannot afford the $8 snack.
        gameStateDataAccess.gameState = new GameState(1, new Player(50, 50, 50, 5), "residence");

        interactor.choose(new ChooseOptionInputData("guide", "more", "buy_snack"));

        assertNotNull(presenter.errorMessage);
        assertEquals(0, generator.requests.size());
    }

    @Test
    void theGeneratorIsNotAskedWhenThereIsNoScriptedLineToRewrite() {
        FakeDialogueGenerator generator = new FakeDialogueGenerator();
        DialogueOption silentOption = new DialogueOption("nod", "Nod",
                new Outcome.Builder().timeBlocksUsed(1).build());
        List<DialogueOption> options = new ArrayList<DialogueOption>();
        options.add(silentOption);
        List<DialogueNode> nodes = new ArrayList<DialogueNode>();
        nodes.add(new DialogueNode("greeting", "Hello.", options));
        NPC vendor = new NPC("vendor", "Vendor", "greeting", nodes);
        interactor = new TalkToNpcInteractor(gameStateDataAccess, new FakeDialogueDataAccess(vendor),
                locationDataAccess, presenter, null, generator);

        interactor.choose(new ChooseOptionInputData("vendor", "greeting", "nod"));

        assertEquals("", presenter.resultData.getMessage());
        assertEquals(0, generator.requests.size());
    }

    // ---------- leave ----------

    @Test
    void leaveGoesBackToTheGameScreen() {
        interactor.leave();

        assertTrue(presenter.wentBackToGame);
    }

    @Test
    void autosaveOccursOnlyWhenDayEnds() {
        ChooseOptionInputData input =
                new ChooseOptionInputData("vendor", "greeting", "be_nice");

        interactor.choose(input);
        assertEquals(0, saveDao.saveCount);
        assertFalse(presenter.resultData.isDayEnded());

        interactor.choose(input);
        assertEquals(0, saveDao.saveCount);
        assertFalse(presenter.resultData.isDayEnded());

        interactor.choose(input);
        assertEquals(1, saveDao.saveCount);
        assertTrue(presenter.resultData.isDayEnded());

        assertEquals("testUser", saveDao.savedUsername);
        assertNotNull(saveDao.savedGame);
        assertEquals(2, saveDao.savedGame.getDay());
        assertEquals(3, saveDao.savedGame.getRemainingTimeBlocks());
        assertNull(presenter.errorMessage);
    }

    @Test
    void autosaveStoresWinningGame() {
        gameStateDataAccess.gameState =
                new GameState(7, new Player(100, 100, 60, 50), "residence");

        ChooseOptionInputData input =
                new ChooseOptionInputData("vendor", "greeting", "be_nice");

        interactor.choose(input);
        interactor.choose(input);
        interactor.choose(input);

        assertEquals(1, saveDao.saveCount);
        assertEquals(GameStatus.WON, saveDao.savedGame.getStatus());
        assertTrue(presenter.resultData.isGameOver());
    }

    @Test
    void autosaveStoresLosingGame() {
        gameStateDataAccess.gameState =
                new GameState(7, new Player(100, 100, 59, 50), "residence");

        ChooseOptionInputData input =
                new ChooseOptionInputData("vendor", "greeting", "be_nice");

        interactor.choose(input);
        interactor.choose(input);
        interactor.choose(input);

        assertEquals(1, saveDao.saveCount);
        assertEquals(GameStatus.LOST, saveDao.savedGame.getStatus());
        assertTrue(presenter.resultData.isGameOver());
    }

    @Test
    void midDayLossIsAutosavedSoItCannotBeReloaded() {
        gameStateDataAccess.gameState =
                new GameState(1, new Player(5, 100, 50, 50), "residence");

        interactor.choose(
                new ChooseOptionInputData("vendor", "greeting", "be_nice"));

        assertEquals(1, saveDao.saveCount);
        assertEquals(GameStatus.LOST, saveDao.savedGame.getStatus());
        assertEquals(1, saveDao.savedGame.getDay());
        assertTrue(presenter.resultData.isGameOver());
    }

    @Test
    void autosaveFailureDoesNotPreventDayTransition() {
        FakeSaveDao failingSaveDao = new FakeSaveDao() {
            @Override
            public void save(String username, GameState game, String name) throws GamePersistenceException {
                throw new GamePersistenceException("Test save failure", new RuntimeException("Simulated failure"));
            }
        };

        Outcome outcome = new Outcome.Builder()
                .timeBlocksUsed(1)
                .build();

        DialogueOption option = new DialogueOption("be_nice", "Be nice", outcome);
        DialogueNode node = new DialogueNode("greeting", "Hello", List.of(option));
        NPC vendor = new NPC("vendor", "Vendor", "greeting", List.of(node));
        AutoSave autoSave = new AutoSave(failingSaveDao, () -> "testUser");

        interactor = new TalkToNpcInteractor(gameStateDataAccess,
                new FakeDialogueDataAccess(vendor), locationDataAccess, presenter, autoSave);

        ChooseOptionInputData input = new ChooseOptionInputData("vendor", "greeting", "be_nice");

        interactor.choose(input);
        interactor.choose(input);
        interactor.choose(input);

        assertEquals(2, gameStateDataAccess.getGameState().getDay());
        assertEquals(3, gameStateDataAccess.getGameState()
                .getRemainingTimeBlocks());

        assertNotNull(presenter.resultData);
        assertEquals("Autosave failed. Please save manually.",
                presenter.errorMessage);
    }
}
