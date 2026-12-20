package restaurant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import restaurant.config.RestaurantConfig;
import restaurant.consumer.Chef;
import restaurant.consumer.Kitchen;
import restaurant.model.Dish;
import restaurant.model.Order;
import restaurant.statistics.StatisticsRecorder;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 45, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class ConsumerTest {


    private static Kitchen createKitchen() {
        return new Kitchen(new RestaurantConfig(
                3, 2, 10, 1, 2, 1,
                1000, 3000, 30000
        ));
    }

    @Test
    void testOrderProcessing()
            throws InterruptedException {

        BlockingQueue<Order> queue = new ArrayBlockingQueue<>(10);
        TestStatistics statistics = new TestStatistics();
        Kitchen kitchen = createKitchen();

        Thread chef = start(new Chef(1, queue, kitchen, statistics));

        awaitState(chef, Thread.State.WAITING);

        queue.add(new Order(
                1, 1, List.of(Dish.PASTA), System.nanoTime()
        ));

        queue.add(new Order(
                2, 1, List.of(Dish.PASTA, Dish.SOUP),
                System.nanoTime()
        ));

        queue.add(Order.POISON_PILL);

        join(chef);

        assertEquals(2, statistics.completed.size());

        assertEquals(1, statistics.completed.get(1));

        assertEquals(2, statistics.completed.get(2));

        assertTrue(queue.isEmpty(), "Queue must be empty");
    }

    @Test
    void testSharedOven()
            throws InterruptedException {

        BlockingQueue<Order> queue = new ArrayBlockingQueue<>(10);
        TestStatistics statistics = new TestStatistics();
        Kitchen kitchen = createKitchen();

        queue.add(new Order(
                1, 1, List.of(Dish.PIZZA), System.nanoTime()
        ));

        queue.add(new Order(
                2, 1, List.of(Dish.PIZZA), System.nanoTime()
        ));

        queue.add(Order.POISON_PILL);
        queue.add(Order.POISON_PILL);

        Thread first = start(new Chef(1, queue, kitchen, statistics));

        awaitState(first, Thread.State.TIMED_WAITING);

        Thread second = start(new Chef(2, queue, kitchen, statistics));

        awaitState(second, Thread.State.WAITING);

        assertEquals(Thread.State.TIMED_WAITING, first.getState(),
                "First chef must occupy the oven");

        join(first);
        join(second);

        assertEquals(2, statistics.completed.size());

        assertTrue(queue.isEmpty(), "Queue must be empty");
    }

    @Test
    void testInterruption()
            throws InterruptedException {

        Kitchen kitchen = createKitchen();
        AtomicBoolean interrupted = new AtomicBoolean(false);
        AtomicBoolean completed = new AtomicBoolean(false);

        Thread first = start(() -> {
            try {
                kitchen.cook(Dish.PIZZA, 1, 1);
            } catch (InterruptedException e) {
                interrupted.set(true);
                Thread.currentThread().interrupt();
            }
        });

        awaitState(first, Thread.State.TIMED_WAITING);

        first.interrupt();
        join(first);

        assertTrue(interrupted.get(),
                "Cooking must react to interruption");

        Thread second = start(() -> {
            try {
                kitchen.cook(Dish.PIZZA, 2, 2);
                completed.set(true);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        join(second);

        assertTrue(completed.get(),
                "Oven must be released after interruption");
    }

    private final AtomicReference<Throwable> failure =
            new AtomicReference<>();

    private Thread start(Runnable task) {
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.setUncaughtExceptionHandler((t, error) -> failure.compareAndSet(null, error));
        thread.start();
        return thread;
    }

    private void join(Thread thread)
            throws InterruptedException {

        thread.join(20000);
        if (failure.get() != null) fail(failure.get());

        assertFalse(thread.isAlive(),
                "Thread must terminate");
    }

    private static void awaitState(Thread thread, Thread.State state)
            throws InterruptedException {

        long deadline = System.nanoTime() + 3_000_000_000L;

        while (thread.getState() != state
                && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }

        assertEquals(state, thread.getState(),
                "Unexpected thread state");
    }



    private static class TestStatistics implements StatisticsRecorder {

        private final Map<Integer, Integer> completed =
                new ConcurrentHashMap<>();

        @Override
        public void recordAcceptedOrder(int orderId) {
        }

        @Override
        public void recordCompletedOrder(
                int chefId,
                int orderId,
                int dishCount,
                long waitingTimeNanos,
                long cookingTimeNanos) {

            assertTrue(waitingTimeNanos >= 0,
                    "Invalid waiting time");

            assertTrue(cookingTimeNanos > 0,
                    "Invalid cooking time");

            assertNull(completed.putIfAbsent(orderId, dishCount),
                    "Duplicate order");
        }
    }
}
