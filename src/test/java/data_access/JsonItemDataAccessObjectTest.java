package data_access;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class JsonItemDataAccessObjectTest {
    @Test
    void loadsCoffeeAndProteinBarEffects() {
        JsonItemDataAccessObject dao = new JsonItemDataAccessObject("items.json");
        assertEquals("Coffee", dao.getItem("coffee").getName());
        assertEquals(20, dao.getItem("coffee").getEffects().getEnergyDelta());
        assertEquals(-5, dao.getItem("coffee").getEffects().getSanityDelta());
        assertEquals(10, dao.getItem("protein_bar").getEffects().getEnergyDelta());
    }
}
