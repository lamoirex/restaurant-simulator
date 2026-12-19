package restaurant.producer;

import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import restaurant.model.Dish;
import restaurant.model.Order;

public class OrderGenerator {
    private final AtomicInteger nextId = new AtomicInteger(1);
    private final Dish[] menu = Dish.values();

    public Order generate(int waiterId) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int count = random.nextInt(1, 4);
        var dishes = new ArrayList<Dish>();
        for (int i = 0; i < count; i++) {
            dishes.add(menu[random.nextInt(menu.length)]);
        }
        return new Order(nextId.getAndIncrement(), waiterId, dishes, System.nanoTime());
    }
}
