package entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InventoryTest {
    @Test
    void inventoryHoldsAtMostFiveItems() {
        Inventory inventory = new Inventory();
        for (int i = 0; i < Inventory.MAX_ITEMS; i++) assertTrue(inventory.add("item" + i));
        assertTrue(inventory.isFull());
        assertFalse(inventory.add("sixth"));
        assertEquals(5, inventory.size());
    }

    @Test
    void gameStateAppliesItemGainAndLoss() {
        GameState game = GameState.startNew();
        game.apply(new Outcome.Builder().gainItem("coffee").build());
        assertTrue(game.getInventory().contains("coffee"));
        game.apply(new Outcome.Builder().effects(new StatEffects(20, -5, 0, 0))
                .loseItem("coffee").build());
        assertFalse(game.getInventory().contains("coffee"));
        assertEquals(95, game.getPlayer().getSanity());
    }

    @Test
    void pickupFlagsResetAtTheStartOfTheNextDay() {
        GameState game = GameState.startNew();
        game.markPickedUpToday("coffee");
        game.startNextDay();
        assertFalse(game.wasPickedUpToday("coffee"));
    }
}
