package restaurant;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import restaurant.model.Dish;
import restaurant.model.Order;

import static org.junit.jupiter.api.Assertions.*;

class OrderTest {
    @Test
    void protectsDishListFromMutation() {
        var menu = new ArrayList<>(List.of(Dish.SOUP));
        var order = new Order(1, 1, menu, System.nanoTime());
        menu.clear();
        assertEquals(List.of(Dish.SOUP), order.dishes());
        assertThrows(UnsupportedOperationException.class, () -> order.dishes().clear());
    }

    @Test
    void reservesShutdownSignal() {
        assertFalse(new Order(1, 1, List.of(Dish.PASTA), 0).isPoisonPill());
        assertTrue(Order.POISON_PILL.isPoisonPill());
        assertThrows(IllegalArgumentException.class, () -> new Order(-1, 1, List.of(Dish.PIZZA), 0));
    }
}
