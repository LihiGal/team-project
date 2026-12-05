package entity;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class InventoryTest {
    @Test
    void inventoryPreservesOrderAndEnforcesCapacity() {
        Inventory inventory = new Inventory();
        for (int i = 0; i < Inventory.MAX_CAPACITY; i++) {
            assertTrue(inventory.add("item_" + i));
        }
        assertFalse(inventory.add("extra"));
        assertEquals(List.of("item_0", "item_1", "item_2", "item_3", "item_4"),
                inventory.getItemIds());
        assertTrue(inventory.remove("item_1"));
        assertEquals(List.of("item_0", "item_2", "item_3", "item_4"), inventory.getItemIds());
    }

    @Test
    void batchRewardDoesNotPartiallyEnterAFullInventory() {
        Inventory inventory = new Inventory(List.of("one", "two", "three", "four"));

        assertFalse(inventory.addAll(List.of("protein_bar", "coffee")));
        assertEquals(List.of("one", "two", "three", "four"), inventory.getItemIds());
    }
}
