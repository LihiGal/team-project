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
import interface_adapter.hud.HudViewModel;
import interface_adapter.new_game.NewGameController;
import interface_adapter.new_game.NewGamePresenter;
import interface_adapter.persistence.PersistenceController;
import interface_adapter.persistence.PersistencePresenter;
import interface_adapter.persistence.PersistenceViewModel;
import interface_adapter.talk_to_npc.DialogueViewModel;
import interface_adapter.talk_to_npc.TalkToNpcController;
import interface_adapter.talk_to_npc.TalkToNpcPresenter;
import interface_adapter.end_day.EndDayController;
import interface_adapter.end_day.EndDayPresenter;
import interface_adapter.result.ResultViewModel;
import use_case.end_day.EndDayInputBoundary;
import use_case.end_day.EndDayInteractor;
import use_case.end_day.EndDayOutputBoundary;
import use_case.GameStateDataAccessInterface;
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
import view.TitleView;
import view.SavedGamesDialog;
import view.ViewManager;
import view.ResultView;
import view.LocationView;
import view.MapView;
import data_access.JsonLocationDataAccessObject;
import data_access.JsonItemDataAccessObject;
import interface_adapter.item.CollectItemController;
import interface_adapter.item.InventoryViewModel;
import interface_adapter.item.ItemPresenter;
import interface_adapter.item.UseItemController;
import use_case.collect_item.CollectItemInteractor;
import use_case.use_item.UseItemInteractor;
import interface_adapter.navigate.LocationViewModel;
import interface_adapter.navigate.MapViewModel;
import interface_adapter.navigate.NavigateController;
import interface_adapter.navigate.NavigatePresenter;
import use_case.navigate.NavigateInteractor;

import java.awt.CardLayout;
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
    private ResultViewModel resultViewModel;
    private ResultView resultView;
    private AutoSave autoSave;
    private LocationView locationView;
    private JsonLocationDataAccessObject locationDataAccessObject;
    private LocationViewModel locationViewModel;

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
     */
    public AppBuilder addTalkToNpcUseCase() {
        DialogueDataAccessInterface dialogueDataAccessObject =
                new JsonDialogueDataAccessObject("dialogues.json");
        TalkToNpcOutputBoundary presenter = new TalkToNpcPresenter(
                dialogueViewModel, hudViewModel, viewManagerModel, gameView.getViewName(), resultViewModel);
        TalkToNpcInputBoundary interactor = new TalkToNpcInteractor(
                gameStateDataAccessObject, dialogueDataAccessObject, presenter, autoSave,
                locationDataAccessObject);
        TalkToNpcController controller = new TalkToNpcController(interactor);

        refreshTalkButton(controller, dialogueDataAccessObject);
        hudViewModel.addPropertyChangeListener(event -> refreshTalkButton(controller, dialogueDataAccessObject));
        dialogueView.setTalkToNpcController(controller);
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
        locationViewModel = new LocationViewModel();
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
        locationDataAccessObject = new JsonLocationDataAccessObject("locations.json");
        NavigateInteractor interactor = new NavigateInteractor(gameStateDataAccessObject,
                locationDataAccessObject, presenter, autoSave);
        mapView.setNavigateController(new NavigateController(interactor));
        return this;
    }

    /** Adds item collection/use and the inventory panel. */
    public AppBuilder addItemUseCases() {
        InventoryViewModel inventoryViewModel = new InventoryViewModel();
        gameView.addInventory(inventoryViewModel);
        JsonItemDataAccessObject itemData = new JsonItemDataAccessObject("items.json");
        ItemPresenter presenter = new ItemPresenter(inventoryViewModel, hudViewModel, gameStateDataAccessObject);
        CollectItemInteractor collect = new CollectItemInteractor(gameStateDataAccessObject, itemData,
                locationDataAccessObject, presenter, autoSave);
        UseItemInteractor use = new UseItemInteractor(gameStateDataAccessObject, itemData, presenter, autoSave);
        CollectItemController collectController = new CollectItemController(collect);
        gameView.setUseItemController(new UseItemController(use));
        refreshPickupButton(collectController, itemData);
        hudViewModel.addPropertyChangeListener(event -> {
            presenter.refreshInventory();
            refreshPickupButton(collectController, itemData);
        });
        return this;
    }

    private void refreshPickupButton(CollectItemController controller, JsonItemDataAccessObject items) {
        if (locationDataAccessObject == null || gameStateDataAccessObject.getGameState() == null) return;
        var game = gameStateDataAccessObject.getGameState();
        var location = locationDataAccessObject.getLocation(game.getCurrentLocationId());
        locationView.clearPickup();
        for (String itemId : location.getPickupItemIds()) {
            if (!game.wasPickedUpToday(itemId) && items.getItem(itemId) != null) {
                locationView.setPickup(itemId, items.getItem(itemId).getName(), controller);
                return;
            }
        }
    }

    private void refreshTalkButton(TalkToNpcController controller,
                                   DialogueDataAccessInterface dialogues) {
        if (locationDataAccessObject == null || locationViewModel == null
                || gameStateDataAccessObject.getGameState() == null) return;
        var game = gameStateDataAccessObject.getGameState();
        var location = locationDataAccessObject.getLocation(game.getCurrentLocationId());
        locationView.clearTalk();
        for (String npcId : location.getNpcIds()) {
            var npc = dialogues.getNpc(npcId);
            if (npc != null) {
                locationView.setTalk(npcId, npc.getName(), controller);
                return;
            }
        }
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
