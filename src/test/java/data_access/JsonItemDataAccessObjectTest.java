package data_access;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class JsonItemDataAccessObjectTest {
    @Test
    void readsCoffeeAndItsEffectFromItemsFile() {
        var items = new JsonItemDataAccessObject("items.json");
        var coffee = items.getItem("coffee");
        assertNotNull(coffee);
        assertEquals("Coffee", coffee.getName());
        assertEquals(20, coffee.getInstantEffects().getEnergyDelta());
        assertEquals(-5, coffee.getInstantEffects().getSanityDelta());
    }
}
