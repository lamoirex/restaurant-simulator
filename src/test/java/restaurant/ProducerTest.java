package restaurant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import java.util.HashSet;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import restaurant.config.RestaurantConfig;
import restaurant.model.Dish;
import restaurant.model.Order;
import restaurant.producer.OrderGenerator;
import restaurant.producer.Waiter;
import restaurant.statistics.Statistics;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ProducerTest {

    @Test
    void testOrderGenerator() {
        var generator = new OrderGenerator();
        var ids = new HashSet<Integer>();
        var dishes = new HashSet<Dish>();

        for (int i = 0; i < 1000; i++) {
            int waiterId = i % 3 + 1;
            var order = generator.generate(waiterId);
            int count = order.dishes().size();
            assertTrue(ids.add(order.id()), "Duplicate order ID");
            assertEquals(waiterId, order.waiterId(), "Wrong waiter ID");
            assertTrue(count >= 1 && count <= 3, "Expected 1 to 3 dishes");
            dishes.addAll(order.dishes());
        }
        assertTrue(dishes.size() > 1, "Always generated the same dish");
    }

    @Test
    void testWaiters() throws InterruptedException {
        var config = new RestaurantConfig(2, 1, 1, 1, 1, 1, 5, 10, 1000);
        var queue = new ArrayBlockingQueue<Order>(1, true);
        var generator = new OrderGenerator();
        var open = new AtomicBoolean(true);
        var statistics = new Statistics(1);
        var waiters = new Thread[2];
        var failure = new AtomicReference<Throwable>();

        for (int i = 0; i < waiters.length; i++) {
            var waiter = new Waiter(i + 1, queue, generator, open, config, statistics);
            waiters[i] = new Thread(waiter, "Waiter-" + (i + 1));
            waiters[i].setDaemon(true);
            waiters[i].setUncaughtExceptionHandler((t, e) -> failure.compareAndSet(null, e));
            waiters[i].start();
        }

        try {
            for (Thread waiter : waiters) {
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(2);
                while (waiter.getState() != Thread.State.WAITING) {
                    assertTrue(System.nanoTime() < deadline, "Waiter did not block");
                    Thread.sleep(1);
                }
            }
            assertEquals(1, queue.size());
            assertEquals(1, statistics.snapshot().accepted());

            queue.remove();
            var first = queue.poll(2, TimeUnit.SECONDS);
            var second = queue.poll(2, TimeUnit.SECONDS);
            assertNotNull(first);
            assertNotNull(second);
            assertNotEquals(first.waiterId(), second.waiterId());
            assertNotEquals(first.id(), second.id());
        } finally {
            open.set(false);
            for (Thread waiter : waiters) {
                waiter.interrupt();
                waiter.join(2000);
                assertFalse(waiter.isAlive(), "Waiter did not stop");
            }
        }
        if (failure.get() != null) fail(failure.get());
        assertEquals(3 + queue.size(), statistics.snapshot().accepted());
    }
}
