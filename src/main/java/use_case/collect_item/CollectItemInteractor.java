package use_case.collect_item;

import entity.GameState;
import entity.GameStatus;
import entity.Item;
import entity.Location;
import entity.Outcome;
import use_case.GameStateDataAccessInterface;
import use_case.ItemDataAccessInterface;
import use_case.LocationDataAccessInterface;

/** Validates and collects a location pickup. */
public final class CollectItemInteractor implements CollectItemInputBoundary {
    private final GameStateDataAccessInterface games;
    private final ItemDataAccessInterface items;
    private final LocationDataAccessInterface locations;
    private final CollectItemOutputBoundary presenter;

    public CollectItemInteractor(GameStateDataAccessInterface games, ItemDataAccessInterface items,
                                 LocationDataAccessInterface locations, CollectItemOutputBoundary presenter) {
        this.games = games; this.items = items; this.locations = locations; this.presenter = presenter;
    }

    public CollectItemInteractor(GameStateDataAccessInterface games, LocationDataAccessInterface locations,
                                 ItemDataAccessInterface items, CollectItemOutputBoundary presenter) {
        this(games, items, locations, presenter);
    }

    @Override public void execute(CollectItemInputData input) {
        GameState game = games.getGameState();
        if (game == null) { presenter.prepareFailView("Start a new game before picking up items."); return; }
        if (game.getStatus() != GameStatus.IN_PROGRESS) { presenter.prepareFailView("This game is over."); return; }
        Item item = items.getItem(input.itemId());
        if (item == null) { presenter.prepareFailView("That item does not exist."); return; }
        Location location = locations.getLocation(game.getCurrentLocationId());
        if (location == null || !location.getPickupItemIds().contains(input.itemId())) {
            presenter.prepareFailView("That item is not available here."); return;
        }
        if (game.getPickedUpToday().contains(input.itemId())) {
            presenter.prepareFailView("You already picked up that item today."); return;
        }
        if (game.getInventory().isFull()) { presenter.prepareFailView("Your inventory is full."); return; }
        game.apply(new Outcome.Builder().gainItem(input.itemId()).message("You picked up " + item.getName() + ".").build());
        game.markPickedUpToday(input.itemId());
        games.saveGameState(game);
        presenter.prepareSuccessView(output(game, true, "You picked up " + item.getName() + "."));
    }

    /** Refreshes pickup and inventory state without putting game logic in AppBuilder. */
    @Override
    public void lookAround() {
        GameState game = games.getGameState();
        if (game == null || game.getStatus() != GameStatus.IN_PROGRESS) {
            presenter.prepareItemView(new CollectItemOutputData(false, ""));
            return;
        }
        presenter.prepareItemView(output(game, false, ""));
    }

    private CollectItemOutputData output(GameState game, boolean success, String message) {
        Location location = locations.getLocation(game.getCurrentLocationId());
        return new CollectItemOutputData(success, message, game.getInventory().getItemIds(),
                location == null ? java.util.List.of() : location.getPickupItemIds());
    }
}
