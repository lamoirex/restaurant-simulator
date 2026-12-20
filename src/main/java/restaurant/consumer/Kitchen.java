package restaurant.consumer;

import restaurant.config.RestaurantConfig;
import restaurant.model.Dish;
import restaurant.model.EquipmentType;

import java.util.EnumMap;
import java.util.concurrent.Semaphore;

public class Kitchen {

    private final EnumMap<EquipmentType, Semaphore> equipment =
            new EnumMap<>(EquipmentType.class);

    public Kitchen(RestaurantConfig config) {
        equipment.put(EquipmentType.OVEN,
                new Semaphore(config.ovenCount(), true));

        equipment.put(EquipmentType.STOVE,
                new Semaphore(config.stoveCount(), true));

        equipment.put(EquipmentType.GRILL,
                new Semaphore(config.grillCount(), true));
    }

    public long cook(Dish dish) throws InterruptedException {
        Semaphore semaphore = equipment.get(dish.getEquipmentType());

        semaphore.acquire();

        try {
            long startedAt = System.nanoTime();

            Thread.sleep(dish.getCookingTimeMs());

            return System.nanoTime() - startedAt;
        } finally {
            semaphore.release();
        }
    }
}