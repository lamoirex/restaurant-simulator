package restaurant.producer;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import restaurant.config.RestaurantConfig;
import restaurant.model.Order;
import restaurant.statistics.StatisticsRecorder;

public class Waiter implements Runnable {
    private final int id;
    private final BlockingQueue<Order> queue;
    private final OrderGenerator generator;
    private final AtomicBoolean isOpen;
    private final RestaurantConfig config;
    private final StatisticsRecorder statistics;

    public Waiter(int id, BlockingQueue<Order> queue, OrderGenerator generator,
                  AtomicBoolean isOpen, RestaurantConfig config, StatisticsRecorder statistics) {
        this.id = id;
        this.queue = queue;
        this.generator = generator;
        this.isOpen = isOpen;
        this.config = config;
        this.statistics = statistics;
    }

    @Override
    public void run() {
        try {
            while (isOpen.get()) {
                long delay = ThreadLocalRandom.current().nextLong(
                        config.minOrderIntervalMs(), config.maxOrderIntervalMs() + 1);
                Thread.sleep(delay);
                if (!isOpen.get()) break;
                Order order = generator.generate(id);
                queue.put(order);
                statistics.recordAcceptedOrder(order.id());
                System.out.printf("Официант %d принял заказ №%d %s%n", id, order.id(), order.dishes());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}