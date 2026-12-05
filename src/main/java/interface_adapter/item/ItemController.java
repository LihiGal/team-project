package interface_adapter.item;

import use_case.collect_item.CollectItemInputBoundary;
import use_case.collect_item.CollectItemInputData;
import use_case.use_item.UseItemInputBoundary;
import use_case.use_item.UseItemInputData;

public final class ItemController {
    private final CollectItemInputBoundary collect;
    private final UseItemInputBoundary use;
    public ItemController(CollectItemInputBoundary collect, UseItemInputBoundary use) {
        this.collect = collect; this.use = use;
    }
    public void collect(String itemId) { collect.execute(new CollectItemInputData(itemId)); }
    public void use(String itemId) { use.execute(new UseItemInputData(itemId)); }
}
