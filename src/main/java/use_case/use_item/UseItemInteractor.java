package use_case.use_item;

import entity.GameState;
import entity.GameStatus;
import entity.Item;
import entity.Outcome;
import use_case.GameStateDataAccessInterface;
import use_case.ItemDataAccessInterface;

/** Applies an item's data-driven effect and removes it from the inventory. */
public final class UseItemInteractor implements UseItemInputBoundary {
    private final GameStateDataAccessInterface games;
    private final ItemDataAccessInterface items;
    private final UseItemOutputBoundary presenter;

    public UseItemInteractor(GameStateDataAccessInterface games, ItemDataAccessInterface items,
                             UseItemOutputBoundary presenter) {
        this.games = games; this.items = items; this.presenter = presenter;
    }

    @Override public void execute(UseItemInputData input) {
        GameState game = games.getGameState();
        if (game == null) { presenter.prepareFailView("Start a new game before using items."); return; }
        if (game.getStatus() != GameStatus.IN_PROGRESS) { presenter.prepareFailView("This game is over."); return; }
        Item item = items.getItem(input.itemId());
        if (item == null || !game.getInventory().contains(input.itemId())) {
            presenter.prepareFailView("You do not have that item."); return;
        }
        if (!item.hasEffect()) { presenter.prepareFailView("There is nothing to use this item on yet."); return; }
        GameStatus status = game.apply(new Outcome.Builder().effects(item.getEffects()).loseItem(input.itemId())
                .message("You used " + item.getName() + ".").build());
        games.saveGameState(game);
        var player = game.getPlayer();
        presenter.prepareSuccessView(new UseItemOutputData("You used " + item.getName() + ".",
                player.getEnergy(), player.getSanity(), player.getAcademicSurvival(), player.getMoney(), status,
                game.getInventory().getItemIds()));
    }
}
