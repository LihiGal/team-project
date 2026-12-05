package app;

import interface_adapter.logout.LogoutController;
import interface_adapter.logout.LogoutPresenter;
import interface_adapter.quit_game.QuitGameController;
import interface_adapter.quit_game.QuitGamePresenter;
import use_case.quit_game.QuitGameInteractor;
import use_case.logout.LogoutInputBoundary;
import use_case.logout.LogoutInteractor;
import use_case.logout.LogoutOutputBoundary;
import interface_adapter.signup.SignupController;
import interface_adapter.signup.SignupPresenter;
import interface_adapter.signup.SignupViewModel;
import use_case.signup.SignupInputBoundary;
import use_case.signup.SignupInteractor;
import use_case.signup.SignupOutputBoundary;
import view.SignupView;
import data_access.SqliteUserDataAccessObject;
import data_access.SqliteConnectionProvider;
import data_access.Pbkdf2PasswordHasher;
import entity.UserSession;
import interface_adapter.login.LoginController;
import interface_adapter.login.LoginPresenter;
import interface_adapter.login.LoginViewModel;
import use_case.login.LoginInputBoundary;
import use_case.login.LoginInteractor;
import use_case.login.LoginOutputBoundary;
import use_case.user.PasswordHasher;
import use_case.user.UserDataAccessInterface;
import view.LoginView;
import data_access.InMemoryGameStateDataAccessObject;
import data_access.JsonDialogueDataAccessObject;
import interface_adapter.ViewManagerModel;
import interface_adapter.hud.HudState;
import interface_adapter.hud.HudViewModel;
import interface_adapter.new_game.NewGameController;
import interface_adapter.new_game.NewGamePresenter;
import interface_adapter.persistence.PersistenceController;
import interface_adapter.persistence.PersistencePresenter;
import interface_adapter.persistence.PersistenceViewModel;
import interface_adapter.talk_to_npc.DialogueViewModel;
import interface_adapter.talk_to_npc.NpcsHereViewModel;
import interface_adapter.talk_to_npc.TalkToNpcController;
import interface_adapter.talk_to_npc.TalkToNpcPresenter;
import interface_adapter.end_day.EndDayController;
import interface_adapter.end_day.EndDayPresenter;
import interface_adapter.result.ResultViewModel;
import use_case.end_day.EndDayInputBoundary;
import use_case.end_day.EndDayInteractor;
import use_case.end_day.EndDayOutputBoundary;
import use_case.GameStateDataAccessInterface;
import use_case.LocationDataAccessInterface;
import use_case.ManageSavesInteractor;
import use_case.SaveGameDataAccessInterface;
import use_case.load_game.LoadGameInteractor;
import use_case.save_game.SaveGameInteractor;
import use_case.new_game.NewGameInputBoundary;
import use_case.new_game.NewGameInteractor;
import use_case.new_game.NewGameOutputBoundary;
import use_case.talk_to_npc.DialogueDataAccessInterface;
import use_case.talk_to_npc.TalkToNpcInputBoundary;
import use_case.talk_to_npc.TalkToNpcInteractor;
import use_case.talk_to_npc.TalkToNpcOutputBoundary;
import use_case.AutoSave;
import view.DialogueView;
import view.GameView;
import view.TalkPanel;
import view.TitleView;
import view.SavedGamesDialog;
import view.ViewManager;
import view.ResultView;
import view.LocationView;
import view.MapView;
import view.InventoryPanel;
import view.PickupPanel;
import view.TranscriptView;
import view.PastRunsDialog;
import interface_adapter.item.InventoryViewModel;
import interface_adapter.item.PickupViewModel;
import interface_adapter.item.ItemController;
import interface_adapter.item.ItemPresenter;
import interface_adapter.transcript.TranscriptViewModel;
import interface_adapter.transcript.PastRunsViewModel;
import interface_adapter.transcript.ViewTranscriptController;
import interface_adapter.transcript.ViewTranscriptPresenter;
import data_access.JsonItemDataAccessObject;
import use_case.collect_item.CollectItemInteractor;
import use_case.use_item.UseItemInteractor;
import use_case.use_item.UseItemInputBoundary;
import use_case.TranscriptDataAccessInterface;
import use_case.view_transcript.ViewTranscriptInteractor;
import data_access.JsonLocationDataAccessObject;
import interface_adapter.navigate.LocationViewModel;
import interface_adapter.navigate.MapViewModel;
import interface_adapter.navigate.NavigateController;
import interface_adapter.navigate.NavigatePresenter;
import use_case.navigate.NavigateInteractor;

import java.awt.CardLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.WindowConstants;
import javax.swing.JOptionPane;

/**
 * Wires the app together (Dependency Injection). This is the only class
 * that knows every concrete class; each story adds its own add...View()
 * and add...UseCase() methods here.
 *
 * Call order: add views first, then use cases, then build().
 */
public class AppBuilder {

    private final JPanel cardPanel = new JPanel();
    private final CardLayout cardLayout = new CardLayout();
    private final ViewManagerModel viewManagerModel = new ViewManagerModel();
    private final ViewManager viewManager;
    private LogoutController logoutController;

    private final GameStateDataAccessInterface gameStateDataAccessObject =
            new InMemoryGameStateDataAccessObject();
    // Shared by the navigate and talk use cases, so the file is read once.
    private final LocationDataAccessInterface locationDataAccessObject =
            new JsonLocationDataAccessObject("locations.json");

    private HudViewModel hudViewModel;
    private GameView gameView;
    private TitleView titleView;
    private final UserDataAccessInterface userDataAccessObject;
    private final PasswordHasher passwordHasher = new Pbkdf2PasswordHasher();
    private final UserSession userSession = new UserSession();
    private LoginViewModel loginViewModel;
    private LoginView loginView;
    private SignupViewModel signupViewModel;
    private SignupView signupView;
    private DialogueViewModel dialogueViewModel;
    private DialogueView dialogueView;
    private final NpcsHereViewModel npcsHereViewModel = new NpcsHereViewModel();
    private LocationView locationView;
    private ResultViewModel resultViewModel;
    private ResultView resultView;
    private AutoSave autoSave;
    private InventoryViewModel inventoryViewModel;
    private PickupPanel pickupPanel;
    private PickupPanel locationPickupPanel;
    private InventoryPanel inventoryPanel;
    private SaveGameDataAccessInterface saves;

    public AppBuilder(SqliteConnectionProvider connections) {
        userDataAccessObject = new SqliteUserDataAccessObject(connections);

        cardPanel.setLayout(cardLayout);
        viewManager = new ViewManager(cardPanel, cardLayout, viewManagerModel);
    }

    public AppBuilder addGameView() {
        hudViewModel = new HudViewModel();
        hudViewModel.addPropertyChangeListener(evt -> {
            if ("error".equals(evt.getPropertyName())) {
                JOptionPane.showMessageDialog(
                        cardPanel,
                        (String) evt.getNewValue(),
                        "Game Error",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
        gameView = new GameView(hudViewModel);
        cardPanel.add(gameView, gameView.getViewName());
        return this;
    }

    /** Adds the New Game use case and its temporary start screen. Requires addGameView(). */
    public AppBuilder addNewGameUseCase() {
        NewGameOutputBoundary presenter =
                new NewGamePresenter(hudViewModel, viewManagerModel, gameView.getViewName());
        NewGameInputBoundary interactor = new NewGameInteractor(gameStateDataAccessObject, presenter);
        NewGameController controller = new NewGameController(interactor);

        titleView = new TitleView(controller);
        cardPanel.add(titleView, titleView.getViewName());
        return this;
    }

    /** Adds the conversation screen. Requires addGameView(), because it shows the same stats. */
    public AppBuilder addDialogueView() {
        dialogueViewModel = new DialogueViewModel();
        dialogueView = new DialogueView(dialogueViewModel, hudViewModel);
        cardPanel.add(dialogueView, dialogueView.getViewName());
        return this;
    }

    public AppBuilder addResultView(){
        resultViewModel = new ResultViewModel();
        resultView = new ResultView(resultViewModel);

        cardPanel.add(resultView, resultView.getViewName());
        return this;
    }

    /**
     * Adds the Talk to an NPC use case. Requires addGameView() and
     * addDialogueView(), because both screens have buttons that use it.
     * Call it after addNavigateUseCase() so the location screen gets its
     * Talk buttons too.
     */
    public AppBuilder addTalkToNpcUseCase() {
        DialogueDataAccessInterface dialogueDataAccessObject =
                new JsonDialogueDataAccessObject("dialogues.json");
        TalkToNpcOutputBoundary presenter = new TalkToNpcPresenter(
                dialogueViewModel, npcsHereViewModel, hudViewModel, viewManagerModel,
                gameView.getViewName(), resultViewModel);
        TalkToNpcInputBoundary interactor = new TalkToNpcInteractor(
                gameStateDataAccessObject, dialogueDataAccessObject, locationDataAccessObject,
                presenter, autoSave);
        TalkToNpcController controller = new TalkToNpcController(interactor);

        dialogueView.setTalkToNpcController(controller);

        // The same Talk buttons go on two screens. A Swing component can
        // only sit in one place, so each screen gets its own panel.
        TalkPanel gameTalkPanel = new TalkPanel(npcsHereViewModel);
        gameTalkPanel.setTalkToNpcController(controller);
        gameView.addTalkPanel(gameTalkPanel);
        if (locationView != null) {
            TalkPanel locationTalkPanel = new TalkPanel(npcsHereViewModel);
            locationTalkPanel.setTalkToNpcController(controller);
            locationView.addTalkPanel(locationTalkPanel);
        }

        // Whenever the stats panel is refreshed (new game, load, a walk,
        // a new day) the player may be standing somewhere else, so check
        // again who is around. The map keeps itself up to date the same way.
        hudViewModel.addPropertyChangeListener(new PropertyChangeListener() {
            @Override
            public void propertyChange(PropertyChangeEvent evt) {
                if (evt.getNewValue() instanceof HudState) {
                    controller.lookAround();
                }
            }
        });
        return this;
    }

    public AppBuilder addLoginView(){
        loginViewModel = new LoginViewModel();
        loginView = new LoginView(loginViewModel);

        loginView.setViewManagerModel(viewManagerModel);

        cardPanel.add(loginView, loginView.getViewName());

        return this;
    }

    public AppBuilder addLoginUseCase(){
        LoginOutputBoundary presenter = new LoginPresenter(loginViewModel, viewManagerModel, titleView.getViewName());
        LoginInputBoundary interactor = new LoginInteractor(userDataAccessObject, presenter, passwordHasher, userSession);
        LoginController controller = new LoginController(interactor);

        loginView.setLoginController(controller);

        return this;
    }

    public AppBuilder addSignupView() {
        signupViewModel = new SignupViewModel();
        signupView = new SignupView(signupViewModel);

        signupView.setViewManagerModel(viewManagerModel);

        cardPanel.add(signupView, signupView.getViewName());

        return this;
    }

    public AppBuilder addSignupUseCase() {
        SignupOutputBoundary presenter =
                new SignupPresenter(
                        signupViewModel,
                        viewManagerModel,
                        loginView.getViewName()
                );

        SignupInputBoundary interactor =
                new SignupInteractor(
                        userDataAccessObject,
                        presenter,
                        passwordHasher
                );

        SignupController controller = new SignupController(interactor);

        signupView.setSignupController(controller);

        return this;
    }

    public AppBuilder addLogoutUseCase() {
        LogoutOutputBoundary presenter =
                new LogoutPresenter(
                        viewManagerModel,
                        loginView.getViewName(),
                        loginView::clearFields
                );

        LogoutInputBoundary interactor =
                new LogoutInteractor(
                        presenter,
                        userSession,
                        gameStateDataAccessObject
                );

        logoutController = new LogoutController(interactor);

        titleView.setLogoutController(logoutController);

        return this;
    }

    public AppBuilder addQuitGameUseCase() {
        QuitGamePresenter presenter = new QuitGamePresenter(
                viewManagerModel,
                titleView.getViewName()
        );

        QuitGameInteractor interactor = new QuitGameInteractor(
                gameStateDataAccessObject,
                presenter
        );

        QuitGameController controller = new QuitGameController(interactor);

        gameView.addQuitGame(controller);

        return this;
    }

    /** Requires addGameView() and addNewGameUseCase(). */
    public AppBuilder addPersistenceUseCases(SaveGameDataAccessInterface saves) {
        this.saves = saves;
        this.autoSave = new AutoSave(saves, userSession::getCurrentUsername);
        PersistenceViewModel feedback = new PersistenceViewModel();
        PersistencePresenter presenter = new PersistencePresenter(
                feedback, hudViewModel, viewManagerModel, gameView.getViewName(), resultViewModel);
        PersistenceController controller = new PersistenceController(
                new SaveGameInteractor(gameStateDataAccessObject, saves, presenter),
                new LoadGameInteractor(gameStateDataAccessObject, saves, presenter),
                new ManageSavesInteractor(saves, presenter), userSession::getCurrentUsername, feedback);
        new SavedGamesDialog(cardPanel, controller, feedback);
        titleView.addLoadGame(controller, feedback);
        gameView.addSaveGame(controller, feedback);
        return this;
    }

    /** Adds the transcript screen and the archived past-runs browser. */
    public AppBuilder addTranscriptUseCase() {
        if (!(saves instanceof TranscriptDataAccessInterface transcriptDataAccess)) {
            throw new IllegalStateException("Transcript persistence is required before Story 10 wiring");
        }
        TranscriptViewModel transcriptViewModel = new TranscriptViewModel();
        PastRunsViewModel pastRunsViewModel = new PastRunsViewModel();
        TranscriptView transcriptView = new TranscriptView(transcriptViewModel, hudViewModel);
        cardPanel.add(transcriptView, transcriptView.getViewName());

        ViewTranscriptPresenter presenter = new ViewTranscriptPresenter(
                transcriptViewModel, pastRunsViewModel, viewManagerModel);
        ViewTranscriptInteractor interactor = new ViewTranscriptInteractor(
                gameStateDataAccessObject, transcriptDataAccess, presenter, userSession::getCurrentUsername);
        ViewTranscriptController controller = new ViewTranscriptController(interactor);

        transcriptView.addBackAction(() -> {
            viewManagerModel.setState(titleView.getViewName());
            viewManagerModel.firePropertyChanged();
        });
        resultView.addTranscriptAction(controller::viewCurrent);
        titleView.addPastRunsAction(() -> new PastRunsDialog(
                cardPanel, controller, pastRunsViewModel).open());
        return this;
    }

    /**
     * Adds the End Day use case.
     * Requires addGameView().
     */
    public AppBuilder addEndDayUseCase(){
        EndDayOutputBoundary presenter = new EndDayPresenter(hudViewModel, resultViewModel, viewManagerModel);
        EndDayInputBoundary interactor = new EndDayInteractor(gameStateDataAccessObject, presenter, autoSave);
        EndDayController controller = new EndDayController(interactor);
        gameView.addEndDay(controller);
        return this;
    }

    /**
     * Adds the campus map, the location screen and the Navigate use case
     * (Story 5). Requires addGameView() and addResultView(); call it after
     * addPersistenceUseCases() so a walk that loses the game is autosaved.
     */
    public AppBuilder addNavigateUseCase() {
        MapViewModel mapViewModel = new MapViewModel();
        LocationViewModel locationViewModel = new LocationViewModel();
        MapView mapView = new MapView(mapViewModel, hudViewModel);
        locationView = new LocationView(locationViewModel, hudViewModel);
        cardPanel.add(locationView, locationView.getViewName());
        gameView.addMap(mapView);
        locationView.addBackAction(() -> {
            viewManagerModel.setState(gameView.getViewName());
            viewManagerModel.firePropertyChanged();
        });

        NavigatePresenter presenter = new NavigatePresenter(hudViewModel, mapViewModel,
                locationViewModel, resultViewModel, viewManagerModel);
        NavigateInteractor interactor = new NavigateInteractor(gameStateDataAccessObject,
                locationDataAccessObject, presenter, autoSave);
        mapView.setNavigateController(new NavigateController(interactor));
        return this;
    }

    /** Adds the data-driven pickup and use-item flow without changing Story 7. */
    public AppBuilder addItemUseCase() {
        JsonItemDataAccessObject itemData = new JsonItemDataAccessObject("items.json");
        inventoryViewModel = new InventoryViewModel();
        PickupViewModel pickupViewModel = new PickupViewModel();
        inventoryPanel = new InventoryPanel(inventoryViewModel, itemData);
        gameView.addInventory(inventoryPanel);
        pickupPanel = new PickupPanel(pickupViewModel, itemData);
        gameView.addPickupPanel(pickupPanel);
        if (locationView != null) {
            locationPickupPanel = new PickupPanel(pickupViewModel, itemData);
            locationView.addPickupPanel(locationPickupPanel);
        }

        ItemPresenter presenter = new ItemPresenter(inventoryViewModel, pickupViewModel, hudViewModel, resultViewModel,
                viewManagerModel, gameView.getViewName());
        CollectItemInteractor collect = new CollectItemInteractor(gameStateDataAccessObject,
                itemData, locationDataAccessObject, presenter);
        UseItemInputBoundary use = new UseItemInteractor(gameStateDataAccessObject, itemData, presenter);
        ItemController controller = new ItemController(collect, use);
        inventoryPanel.setController(controller);
        pickupPanel.setController(controller);
        if (locationPickupPanel != null) locationPickupPanel.setController(controller);

        hudViewModel.addPropertyChangeListener(evt -> {
            if (evt.getNewValue() instanceof HudState) {
                collect.lookAround();
            }
        });
        collect.lookAround();
        return this;
    }

    public JFrame build() {
        JFrame application = new JFrame("UofTears: Survive the Semester");
        application.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        application.add(cardPanel);

        resultView.addBackAction(() -> {
            viewManagerModel.setState(titleView.getViewName());
            viewManagerModel.firePropertyChanged();
        });

        viewManagerModel.setState(loginView.getViewName());
        viewManagerModel.firePropertyChanged();
        return application;
    }
}
