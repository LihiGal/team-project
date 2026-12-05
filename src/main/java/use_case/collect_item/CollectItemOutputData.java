package use_case.collect_item;
import java.util.List;
public record CollectItemOutputData(boolean success, String message, List<String> inventoryItemIds,
                                    List<String> availableItemIds) {
    public CollectItemOutputData(boolean success, String message) {
        this(success, message, List.of(), List.of());
    }

    public CollectItemOutputData(boolean success, String message, List<String> inventoryItemIds) {
        this(success, message, inventoryItemIds, List.of());
    }
}
