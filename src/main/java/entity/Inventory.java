package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The player's ordered inventory. */
public final class Inventory {
    public static final int MAX_ITEMS = 5;
    private final List<String> itemIds = new ArrayList<>();

    public boolean add(String itemId) {
        if (isFull()) return false;
        itemIds.add(itemId);
        return true;
    }

    public boolean remove(String itemId) { return itemIds.remove(itemId); }
    public boolean contains(String itemId) { return itemIds.contains(itemId); }
    public boolean isFull() { return itemIds.size() >= MAX_ITEMS; }
    public int size() { return itemIds.size(); }
    public List<String> getItemIds() { return Collections.unmodifiableList(new ArrayList<>(itemIds)); }
}
