package interface_adapter.item;

import entity.GameStatus;
import interface_adapter.ViewManagerModel;
import interface_adapter.hud.HudState;
import interface_adapter.hud.HudViewModel;
import interface_adapter.result.ResultState;
import interface_adapter.result.ResultViewModel;
import use_case.collect_item.CollectItemOutputBoundary;
import use_case.collect_item.CollectItemOutputData;
import use_case.use_item.UseItemOutputBoundary;
import use_case.use_item.UseItemOutputData;

/** Updates the inventory/stat views and routes a use-item loss to the result screen. */
public final class ItemPresenter implements CollectItemOutputBoundary, UseItemOutputBoundary {
    private final InventoryViewModel inventory;
    private final PickupViewModel pickups;
    private final HudViewModel hud;
    private final ResultViewModel result;
    private final ViewManagerModel views;
    public ItemPresenter(InventoryViewModel inventory, PickupViewModel pickups, HudViewModel hud, ResultViewModel result,
                         ViewManagerModel views, String gameViewName) {
        this.inventory = inventory; this.pickups = pickups;
        this.hud = hud; this.result = result; this.views = views;
    }

    public ItemPresenter(InventoryViewModel inventory, HudViewModel hud, ResultViewModel result,
                         ViewManagerModel views, String gameViewName) {
        this(inventory, new PickupViewModel(), hud, result, views, gameViewName);
    }
    @Override public void prepareItemView(CollectItemOutputData output) {
        inventory.setItemIds(output.inventoryItemIds());
        pickups.setItemIds(output.availableItemIds());
    }
    @Override public void prepareSuccessView(CollectItemOutputData output) {
        prepareItemView(output);
    }
    @Override public void prepareSuccessView(UseItemOutputData output) {
        inventory.setItemIds(output.inventoryItemIds());
        HudState state = new HudState(hud.getState());
        state.setEnergy(output.energy()); state.setSanity(output.sanity());
        state.setAcademicSurvival(output.academicSurvival()); state.setMoney(output.money());
        hud.setState(state); hud.firePropertyChanged();
        if (output.status() != GameStatus.IN_PROGRESS) {
            ResultState finished = ResultState.forFinishedGame(output.status(), output.energy(), output.sanity(), output.academicSurvival());
            finished.setLastEvent(output.message()); result.setState(finished); result.firePropertyChanged();
            views.setState(result.getViewName()); views.firePropertyChanged();
        }
    }
    @Override public void prepareFailView(String message) { hud.firePropertyChanged("error", message); }
}
