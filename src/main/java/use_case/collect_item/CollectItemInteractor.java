package use_case.collect_item;

import entity.GameState;
import entity.Item;
import entity.Outcome;
import use_case.AutoSave;
import use_case.GameStateDataAccessInterface;
import use_case.ItemDataAccessInterface;
import use_case.LocationDataAccessInterface;

public final class CollectItemInteractor implements CollectItemInputBoundary {
    private final GameStateDataAccessInterface games;
    private final ItemDataAccessInterface items;
    private final LocationDataAccessInterface locations;
    private final CollectItemOutputBoundary presenter;
    private final AutoSave autoSave;

    public CollectItemInteractor(GameStateDataAccessInterface games, ItemDataAccessInterface items,
                                 LocationDataAccessInterface locations, CollectItemOutputBoundary presenter,
                                 AutoSave autoSave) {
        this.games = games; this.items = items; this.locations = locations;
        this.presenter = presenter; this.autoSave = autoSave;
    }

    @Override public void execute(CollectItemInputData input) {
        GameState game = games.getGameState();
        if (game == null || game.getStatus().name().equals("WON") || game.getStatus().name().equals("LOST")) {
            presenter.prepareFailView("Start a game before picking up an item."); return;
        }
        Item item = items.getItem(input.itemId());
        var location = locations.getLocation(game.getCurrentLocationId());
        if (item == null || location == null || !location.getPickupItemIds().contains(input.itemId())) {
            presenter.prepareFailView("That item is not available here."); return;
        }
        if (game.wasPickedUpToday(input.itemId())) {
            presenter.prepareFailView("You already picked up that item today."); return;
        }
        if (game.getInventory().isFull()) {
            presenter.prepareFailView("Your inventory is full (maximum 5 items)."); return;
        }
        game.apply(new Outcome.Builder().gainItem(item.getId()).message("You picked up " + item.getName() + ".").build());
        game.markPickedUpToday(item.getId());
        try { autoSave.save(game); } catch (Exception e) { presenter.prepareFailView("Autosave failed. Please save manually."); }
        presenter.prepareSuccessView(new CollectItemOutputData(item.getId(), item.getName(),
                "You picked up " + item.getName() + "."));
    }
}
