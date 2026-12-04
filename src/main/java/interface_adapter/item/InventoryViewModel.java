package interface_adapter.item;
import interface_adapter.ViewModel;
public final class InventoryViewModel extends ViewModel<InventoryState> {
    public static final String VIEW_NAME = "inventory";
    public static final String ERROR_PROPERTY = "error";
    public InventoryViewModel() { super(VIEW_NAME); setState(InventoryState.empty()); }
}
