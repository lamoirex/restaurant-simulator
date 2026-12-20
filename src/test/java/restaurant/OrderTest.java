package restaurant;

import java.util.ArrayList;
import java.util.List;
import restaurant.model.Dish;
import restaurant.model.Order;

public class OrderTest {
    public static void main(String[] args) {
        var menu = new ArrayList<>(List.of(Dish.SOUP));
        var order = new Order(1, 1, menu, System.nanoTime());
        menu.clear();
        if (!order.dishes().equals(List.of(Dish.SOUP))) {
            throw new AssertionError("Order changed after submission");
        }
        if (order.isPoisonPill() || !Order.POISON_PILL.isPoisonPill()) {
            throw new AssertionError("Invalid shutdown signal");
        }
        try {
            new Order(-1, 1, List.of(Dish.PIZZA), 0);
            throw new AssertionError("Reserved ID accepted");
        } catch (IllegalArgumentException expected) {
            System.out.println("OrderTest OK");
        }
    }
}
