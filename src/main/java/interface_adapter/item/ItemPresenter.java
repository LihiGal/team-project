package interface_adapter.item;

import entity.GameState;
import interface_adapter.hud.HudState;
import interface_adapter.hud.HudViewModel;
import use_case.collect_item.*;
import use_case.use_item.*;
import use_case.GameStateDataAccessInterface;

public final class ItemPresenter implements CollectItemOutputBoundary, UseItemOutputBoundary {
    private final InventoryViewModel inventory;
    private final HudViewModel hud;
    private final GameStateDataAccessInterface games;
    public ItemPresenter(InventoryViewModel inventory, HudViewModel hud,
                         GameStateDataAccessInterface games) {
        this.inventory = inventory; this.hud = hud; this.games = games;
    }
    public void refreshInventory() {
        GameState game = games.getGameState();
        if (game == null) return;
        inventory.setState(new InventoryState(game.getInventory().getItemIds(), "", ""));
        inventory.firePropertyChanged();
    }
    public void refresh() {
        GameState game = games.getGameState();
        if (game == null) return;
        refreshInventory();
        HudState state = new HudState(hud.getState());
        state.setDay(game.getDay()); state.setRemainingTimeBlocks(game.getRemainingTimeBlocks());
        state.setEnergy(game.getPlayer().getEnergy()); state.setSanity(game.getPlayer().getSanity());
        state.setAcademicSurvival(game.getPlayer().getAcademicSurvival()); state.setMoney(game.getPlayer().getMoney());
        hud.setState(state); hud.firePropertyChanged();
    }
    @Override public void prepareSuccessView(CollectItemOutputData output) { refresh(); InventoryState state = inventory.getState(); inventory.setState(new InventoryState(state.itemIds(), output.message(), "")); inventory.firePropertyChanged(); }
    @Override public void prepareSuccessView(UseItemOutputData output) { refresh(); InventoryState state = inventory.getState(); inventory.setState(new InventoryState(state.itemIds(), output.message(), "")); inventory.firePropertyChanged(); }
    @Override public void prepareFailView(String message) { GameState game = games.getGameState(); inventory.setState(new InventoryState(game == null ? java.util.List.of() : game.getInventory().getItemIds(), "", message)); inventory.firePropertyChanged(InventoryViewModel.ERROR_PROPERTY); }
}
