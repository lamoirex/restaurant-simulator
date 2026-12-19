package restaurant;

import java.util.HashSet;
import restaurant.model.Dish;
import restaurant.producer.OrderGenerator;

public class ProducerTest {
    public static void main(String[] args) {
        testOrderGenerator();
        System.out.println("ProducerTest OK");
    }

    private static void testOrderGenerator() {
        var generator = new OrderGenerator();
        var ids = new HashSet<Integer>();
        var dishes = new HashSet<Dish>();

        for (int i = 0; i < 1000; i++) {
            int waiterId = i % 3 + 1;
            var order = generator.generate(waiterId);
            if (!ids.add(order.id())) {
                throw new AssertionError("Duplicate order ID");
            }
            if (order.waiterId() != waiterId) {
                throw new AssertionError("Wrong waiter ID");
            }
            if (order.dishes().size() < 1 || order.dishes().size() > 3) {
                throw new AssertionError("Expected 1 to 3 dishes");
            }
            dishes.addAll(order.dishes());
        }

        if (dishes.size() < 2) {
            throw new AssertionError("Always generated the same dish");
        }
    }
}
