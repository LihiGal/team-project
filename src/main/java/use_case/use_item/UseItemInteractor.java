package use_case.use_item;

import entity.GameState;
import entity.Item;
import entity.Outcome;
import use_case.AutoSave;
import use_case.GameStateDataAccessInterface;
import use_case.ItemDataAccessInterface;

public final class UseItemInteractor implements UseItemInputBoundary {
    private final GameStateDataAccessInterface games;
    private final ItemDataAccessInterface items;
    private final UseItemOutputBoundary presenter;
    private final AutoSave autoSave;

    public UseItemInteractor(GameStateDataAccessInterface games, ItemDataAccessInterface items,
                             UseItemOutputBoundary presenter, AutoSave autoSave) {
        this.games = games; this.items = items; this.presenter = presenter; this.autoSave = autoSave;
    }

    @Override public void execute(UseItemInputData input) {
        GameState game = games.getGameState();
        Item item = items.getItem(input.itemId());
        if (game == null || item == null || !game.getInventory().contains(input.itemId())) {
            presenter.prepareFailView("You do not have that item."); return;
        }
        game.apply(new Outcome.Builder().effects(item.getInstantEffects()).loseItem(item.getId())
                .message("You used " + item.getName() + ".").build());
        try { autoSave.save(game); } catch (Exception e) { presenter.prepareFailView("Autosave failed. Please save manually."); }
        presenter.prepareSuccessView(new UseItemOutputData(item.getId(), "You used " + item.getName() + "."));
    }
}
