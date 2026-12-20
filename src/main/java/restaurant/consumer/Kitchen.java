package restaurant.consumer;

import java.util.EnumMap;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import restaurant.config.RestaurantConfig;
import restaurant.model.Dish;
import restaurant.model.EquipmentType;
import restaurant.simulation.EventLog;

public class Kitchen {
    private final EnumMap<EquipmentType, Equipment> equipment = new EnumMap<>(EquipmentType.class);

    public Kitchen(RestaurantConfig config) {
        equipment.put(EquipmentType.OVEN, new Equipment("Печь", config.ovenCount()));
        equipment.put(EquipmentType.STOVE, new Equipment("Плита", config.stoveCount()));
        equipment.put(EquipmentType.GRILL, new Equipment("Гриль", config.grillCount()));
    }

    public long cook(Dish dish, int chefId, int orderId) throws InterruptedException {
        Equipment resource = equipment.get(dish.getEquipmentType());
        String task = "Повар " + chefId + " | Заказ №" + orderId + " | " + dish;
        resource.acquire(task);
        try {
            long start = System.nanoTime();
            Thread.sleep(dish.getCookingTimeMs());
            return System.nanoTime() - start;
        } finally {
            resource.release(task);
        }
    }

    private static final class Equipment {
        private final String name;
        private final int capacity;
        private final Semaphore permits;
        private int busy;

        Equipment(String name, int capacity) {
            this.name = name;
            this.capacity = capacity;
            permits = new Semaphore(capacity, true);
        }

        void acquire(String task) throws InterruptedException {
            synchronized (this) {
                // The timed overload respects the semaphore's FIFO policy.
                if (permits.tryAcquire(0, TimeUnit.MILLISECONDS)) {
                    acquired(task);
                    return;
                }
                EventLog.log("%s | %s — ожидание", task, name);
            }
            // Never wait for a permit while holding the equipment monitor.
            permits.acquire();
            synchronized (this) {
                acquired(task);
            }
        }

        private void acquired(String task) {
            busy++;
            EventLog.log("%s | %s — занято [%d/%d]", task, name, busy, capacity);
        }

        synchronized void release(String task) {
            busy--;
            permits.release();
            EventLog.log("%s | %s — освобождено, занято [%d/%d]", task, name, busy, capacity);
        }
    }
}
