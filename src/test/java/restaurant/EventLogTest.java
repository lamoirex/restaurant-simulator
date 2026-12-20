package restaurant;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;
import restaurant.config.RestaurantConfig;
import restaurant.consumer.Chef;
import restaurant.consumer.Kitchen;
import restaurant.model.Dish;
import restaurant.model.Order;
import restaurant.producer.OrderGenerator;
import restaurant.producer.Waiter;
import restaurant.statistics.Statistics;

import static org.junit.jupiter.api.Assertions.*;

@ResourceLock(Resources.SYSTEM_OUT)
@Timeout(10)
class EventLogTest {
    private final PrintStream console = System.out;
    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private final RestaurantConfig config = new RestaurantConfig(1, 1, 1, 1, 1, 1, 1, 1, 100);
    private final Statistics statistics = new Statistics(1);
    private final AtomicBoolean open = new AtomicBoolean(true);

    @BeforeEach
    void captureLog() {
        System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
    }

    @AfterEach
    void restoreConsole() {
        System.setOut(console);
    }

    @Test
    void logsAcceptanceFirstEvenWhenChefTakesOrderBeforePutReturns() throws InterruptedException {
        var taken = new CountDownLatch(1);
        var cooking = new CountDownLatch(1);
        var queue = new ArrayBlockingQueue<Order>(1) {
            @Override
            public void put(Order order) throws InterruptedException {
                super.put(order);
                open.set(false);
                assertTrue(taken.await(2, TimeUnit.SECONDS));
                assertFalse(cooking.await(100, TimeUnit.MILLISECONDS), "Cooking before acceptance");
            }

            @Override
            public Order take() throws InterruptedException {
                Order order = super.take();
                taken.countDown();
                return order;
            }
        };
        var kitchen = new Kitchen(config) {
            @Override
            public long cook(Dish dish, int chefId, int orderId) {
                cooking.countDown();
                return 1;
            }
        };
        Thread chef = new Thread(new Chef(1, queue, kitchen, statistics));
        chef.setDaemon(true);
        chef.start();
        try {
            new Waiter(1, queue, new OrderGenerator(), open, config, statistics).run();
            assertTrue(queue.offer(Order.POISON_PILL));
            chef.join(2000);
            assertFalse(chef.isAlive());
        } finally {
            chef.interrupt();
        }
        String log = output.toString(StandardCharsets.UTF_8);
        int accepted = log.indexOf("принял заказ №1");
        int started = log.indexOf("начал готовить заказ №1");
        int completed = log.indexOf("выполнил заказ №1");
        assertTrue(accepted >= 0 && accepted < started && started < completed, log);
        assertTrue(log.contains("Очередь 0/1"), log);
        assertTrue(statistics.snapshot().allCompleted());
    }

    @Test
    void interruptedPutDoesNotAnnounceAcceptance() throws InterruptedException {
        var attempted = new CountDownLatch(1);
        var queue = new ArrayBlockingQueue<Order>(1) {
            @Override
            public void put(Order order) throws InterruptedException {
                attempted.countDown();
                super.put(order);
            }
        };
        queue.add(new Order(2, 1, List.of(Dish.SOUP), 0));
        var waiter = new Thread(new Waiter(1, queue, new OrderGenerator(), open, config, statistics));
        waiter.setDaemon(true);
        waiter.start();
        try {
            assertTrue(attempted.await(2, TimeUnit.SECONDS));
        } finally {
            waiter.interrupt();
            waiter.join(2000);
        }
        assertFalse(waiter.isAlive());
        assertEquals(0, statistics.snapshot().accepted());
        assertFalse(output.toString(StandardCharsets.UTF_8).contains("принял заказ"));
    }
}
