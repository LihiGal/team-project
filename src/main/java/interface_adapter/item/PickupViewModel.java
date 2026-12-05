package interface_adapter.item;

import interface_adapter.ViewModel;
import java.util.List;

/** View state for pickups available at the player's current location. */
public final class PickupViewModel extends ViewModel<List<String>> {
    public PickupViewModel() {
        super("pickups");
        setState(List.of());
    }

    public void setItemIds(List<String> itemIds) {
        setState(List.copyOf(itemIds));
        firePropertyChanged();
    }
}
