package use_case.collect_item;

import entity.GameState;
import entity.Inventory;
import entity.Item;
import entity.Location;
import entity.StatEffects;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.GameStateDataAccessInterface;
import use_case.ItemDataAccessInterface;
import use_case.LocationDataAccessInterface;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CollectItemInteractorTest {
    private GameState game;
    private FakeGameState games;
    private FakePresenter presenter;
    private CollectItemInteractor interactor;

    @BeforeEach
    void setUp() {
        game = GameState.startNew();
        games = new FakeGameState(game);
        presenter = new FakePresenter();
        interactor = new CollectItemInteractor(games, new FakeItems(), new FakeLocations(), presenter);
    }

    @Test
    void collectsPickupOnlyAtCurrentLocationAndOnlyOncePerDay() {
        interactor.execute(new CollectItemInputData("coffee"));
        assertEquals(List.of("coffee"), game.getInventory().getItemIds());
        assertTrue(game.getPickedUpToday().contains("coffee"));

        interactor.execute(new CollectItemInputData("coffee"));
        assertEquals("You already picked up that item today.", presenter.error);
    }

    @Test
    void refusesWrongBuildingAndFullInventory() {
        game = new GameState(1, game.getPlayer(), "robarts");
        games.saveGameState(game);
        interactor.execute(new CollectItemInputData("coffee"));
        assertEquals("That item is not available here.", presenter.error);

        game = GameState.startNew();
        for (int i = 0; i < Inventory.MAX_CAPACITY; i++) {
            game.getInventory().add("item_" + i);
        }
        games.saveGameState(game);
        interactor.execute(new CollectItemInputData("coffee"));
        assertEquals("Your inventory is full.", presenter.error);
    }

    private static final class FakeGameState implements GameStateDataAccessInterface {
        private GameState game;
        private FakeGameState(GameState game) { this.game = game; }
        @Override public void saveGameState(GameState gameState) { game = gameState; }
        @Override public GameState getGameState() { return game; }
    }

    private static final class FakeItems implements ItemDataAccessInterface {
        private final Map<String, Item> items = Map.of(
                "coffee", new Item("coffee", "Coffee", "", new StatEffects(20, -5, 0, 0)));
        @Override public Item getItem(String itemId) { return items.get(itemId); }
        @Override public List<Item> getAllItems() { return List.copyOf(items.values()); }
    }

    private static final class FakeLocations implements LocationDataAccessInterface {
        private final Location residence = new Location("residence", "Residence", "", Set.of(), false,
                List.of(), List.of("coffee"));
        private final Location robarts = new Location("robarts", "Robarts", "", Set.of(), false,
                List.of(), List.of());
        @Override public Location getLocation(String id) {
            return id.equals("residence") ? residence : id.equals("robarts") ? robarts : null;
        }
        @Override public List<Location> getAllLocations() { return List.of(residence, robarts); }
    }

    private static final class FakePresenter implements CollectItemOutputBoundary {
        private String error;
        @Override public void prepareItemView(CollectItemOutputData output) { }
        @Override public void prepareSuccessView(CollectItemOutputData output) { }
        @Override public void prepareFailView(String message) { error = message; }
    }
}
