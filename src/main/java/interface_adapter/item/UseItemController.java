package interface_adapter.item;
import use_case.use_item.*;
public final class UseItemController {
    private final UseItemInputBoundary interactor;
    public UseItemController(UseItemInputBoundary interactor) { this.interactor = interactor; }
    public void execute(String itemId) { interactor.execute(new UseItemInputData(itemId)); }
}
