package restaurant;

import java.util.HashSet;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import restaurant.config.RestaurantConfig;
import restaurant.model.Dish;
import restaurant.model.Order;
import restaurant.producer.OrderGenerator;
import restaurant.producer.Waiter;
import restaurant.statistics.Statistics;

public class ProducerTest {
    public static void main(String[] args) throws InterruptedException {
        testOrderGenerator();
        testWaiters();
        System.out.println("ProducerTest OK");
    }

    private static void testOrderGenerator() {
        var generator = new OrderGenerator();
        var ids = new HashSet<Integer>();
        var dishes = new HashSet<Dish>();

        for (int i = 0; i < 1000; i++) {
            int waiterId = i % 3 + 1;
            var order = generator.generate(waiterId);
            int count = order.dishes().size();
            check(ids.add(order.id()), "Duplicate order ID");
            check(order.waiterId() == waiterId, "Wrong waiter ID");
            check(count >= 1 && count <= 3, "Expected 1 to 3 dishes");
            dishes.addAll(order.dishes());
        }
        check(dishes.size() > 1, "Always generated the same dish");
    }

    private static void testWaiters() throws InterruptedException {
        var config = new RestaurantConfig(2, 1, 1, 1, 1, 1, 5, 10, 1000);
        var queue = new ArrayBlockingQueue<Order>(1, true);
        var generator = new OrderGenerator();
        var open = new AtomicBoolean(true);
        var statistics = new Statistics(1);
        var waiters = new Thread[2];

        for (int i = 0; i < waiters.length; i++) {
            var waiter = new Waiter(i + 1, queue, generator, open, config, statistics);
            waiters[i] = new Thread(waiter, "Waiter-" + (i + 1));
            waiters[i].setDaemon(true);
            waiters[i].start();
        }

        try {
            for (Thread waiter : waiters) {
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
                while (waiter.getState() != Thread.State.WAITING) {
                    check(System.nanoTime() < deadline, "Waiter did not block");
                    Thread.sleep(1);
                }
            }
            check(queue.size() == 1 && statistics.snapshot().accepted() == 1, "Expected one accepted order");

            queue.remove();
            var first = queue.poll(2, TimeUnit.SECONDS);
            var second = queue.poll(2, TimeUnit.SECONDS);
            check(first != null && second != null, "Missing orders");
            check(first.waiterId() != second.waiterId(), "Expected both waiters");
            check(first.id() != second.id(), "Duplicate order ID");
        } finally {
            open.set(false);
            for (Thread waiter : waiters) {
                waiter.interrupt();
                waiter.join(2000);
                check(!waiter.isAlive(), "Waiter did not stop");
            }
        }
        check(statistics.snapshot().accepted() == 3 + queue.size(), "Wrong accepted order count");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
