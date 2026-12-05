package use_case;

import entity.Item;
import java.util.List;

/** Source of item definitions, independent of the item use cases. */
public interface ItemDataAccessInterface {
    Item getItem(String itemId);
    List<Item> getAllItems();
}
