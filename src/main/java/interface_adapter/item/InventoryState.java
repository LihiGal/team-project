package interface_adapter.item;
import java.util.List;
public record InventoryState(List<String> itemIds, String message, String error) {
    public static InventoryState empty() { return new InventoryState(List.of(), "", ""); }
}
