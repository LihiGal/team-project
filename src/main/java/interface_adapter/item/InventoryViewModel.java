package interface_adapter.item;

import interface_adapter.ViewModel;
import java.util.List;

public final class InventoryViewModel extends ViewModel<List<String>> {
    public InventoryViewModel() { super("inventory"); setState(List.of()); }
    public void setItemIds(List<String> ids) { setState(List.copyOf(ids)); firePropertyChanged(); }
}
