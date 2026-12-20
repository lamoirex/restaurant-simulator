package restaurant.model;

import java.util.List;

public record Order(int id, int waiterId, List<Dish> dishes, long createdAtNanos) {
    public static final Order POISON_PILL = new Order(-1, -1, List.of(), 0);

    public Order {
        dishes = List.copyOf(dishes);
        boolean stop = id == -1 && waiterId == -1 && dishes.isEmpty() && createdAtNanos == 0;
        if (!stop && (id <= 0 || waiterId <= 0 || dishes.isEmpty())) {
            throw new IllegalArgumentException("Expected positive IDs and at least one dish");
        }
    }

    public boolean isPoisonPill() {
        return id == -1;
    }
}
