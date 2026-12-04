package interface_adapter.item;
import use_case.collect_item.*;
public final class CollectItemController {
    private final CollectItemInputBoundary interactor;
    public CollectItemController(CollectItemInputBoundary interactor) { this.interactor = interactor; }
    public void execute(String itemId) { interactor.execute(new CollectItemInputData(itemId)); }
}
