package entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Collection;

/** An ordered inventory with the game's fixed five-item capacity. */
public final class Inventory {
    public static final int MAX_CAPACITY = 5;
    private final List<String> itemIds = new ArrayList<>();

    public Inventory() { }

    public Inventory(List<String> itemIds) {
        for (String itemId : itemIds) {
            add(itemId);
        }
    }

    public boolean add(String itemId) {
        if (itemId == null || isFull()) return false;
        itemIds.add(itemId);
        return true;
    }

    public boolean addItem(String itemId) { return add(itemId); }

    /** Returns whether every item can fit without partially changing the inventory. */
    public boolean canAddAll(Collection<String> ids) {
        return ids != null && itemIds.size() + ids.size() <= MAX_CAPACITY
                && ids.stream().noneMatch(id -> id == null);
    }

    /** Adds a batch atomically, preserving the order supplied by the outcome. */
    public boolean addAll(Collection<String> ids) {
        if (!canAddAll(ids)) return false;
        itemIds.addAll(ids);
        return true;
    }

    public boolean remove(String itemId) {
        return itemIds.remove(itemId);
    }

    public boolean removeItem(String itemId) { return remove(itemId); }

    public boolean contains(String itemId) { return itemIds.contains(itemId); }
    public boolean isFull() { return itemIds.size() >= MAX_CAPACITY; }
    public int size() { return itemIds.size(); }
    public int getSize() { return size(); }
    public List<String> getItemIds() { return Collections.unmodifiableList(itemIds); }
    public List<String> getItems() { return getItemIds(); }
}
