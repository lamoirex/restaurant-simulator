package restaurant;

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

public class ConsumerTest {

    public static void main(String[] args) throws InterruptedException {
        testOrderProcessing();
        testSharedOven();
        testInterruption();

        System.out.println("ConsumerTest OK");
    }

    private static Kitchen createKitchen() {
        return new Kitchen(new RestaurantConfig(
                3, 2, 10, 1, 2, 1,
                1000, 3000, 30000
        ));
    }

    private static void testOrderProcessing()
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

        check(statistics.completed.size() == 2,
                "Two orders must be completed");

        check(statistics.completed.get(1) == 1,
                "First order must contain one dish");

        check(statistics.completed.get(2) == 2,
                "Second order must contain two dishes");

        check(queue.isEmpty(), "Queue must be empty");

        System.out.println("Order processing test passed");
    }

    private static void testSharedOven()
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

        check(first.getState() == Thread.State.TIMED_WAITING,
                "First chef must occupy the oven");

        join(first);
        join(second);

        check(statistics.completed.size() == 2,
                "Both orders must be completed");

        check(queue.isEmpty(), "Queue must be empty");

        System.out.println("Shared oven test passed");
    }

    private static void testInterruption()
            throws InterruptedException {

        Kitchen kitchen = createKitchen();
        AtomicBoolean interrupted = new AtomicBoolean(false);
        AtomicBoolean completed = new AtomicBoolean(false);

        Thread first = start(() -> {
            try {
                kitchen.cook(Dish.PIZZA);
            } catch (InterruptedException e) {
                interrupted.set(true);
                Thread.currentThread().interrupt();
            }
        });

        awaitState(first, Thread.State.TIMED_WAITING);

        first.interrupt();
        join(first);

        check(interrupted.get(),
                "Cooking must react to interruption");

        Thread second = start(() -> {
            try {
                kitchen.cook(Dish.PIZZA);
                completed.set(true);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        join(second);

        check(completed.get(),
                "Oven must be released after interruption");

        System.out.println("Interruption test passed");
    }

    private static Thread start(Runnable task) {
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.start();
        return thread;
    }

    private static void join(Thread thread)
            throws InterruptedException {

        thread.join(20000);

        check(!thread.isAlive(),
                "Thread must terminate");
    }

    private static void awaitState(Thread thread, Thread.State state)
            throws InterruptedException {

        long deadline = System.nanoTime() + 3_000_000_000L;

        while (thread.getState() != state
                && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }

        check(thread.getState() == state,
                "Unexpected thread state");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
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

            check(waitingTimeNanos >= 0,
                    "Invalid waiting time");

            check(cookingTimeNanos > 0,
                    "Invalid cooking time");

            check(completed.putIfAbsent(orderId, dishCount) == null,
                    "Duplicate order");
        }
    }
}