package use_case;

import entity.Item;
import java.util.List;

public interface ItemDataAccessInterface {
    Item getItem(String itemId);
    List<Item> getAllItems();
}
