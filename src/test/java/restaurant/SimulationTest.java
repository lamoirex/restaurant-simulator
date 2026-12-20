package restaurant;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Timeout;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import restaurant.config.RestaurantConfig;
import restaurant.model.Dish;
import restaurant.model.Order;
import restaurant.simulation.Restaurant;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 10, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class SimulationTest {
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void closesWithFullOrEmptyQueue(boolean busy) throws InterruptedException {
        var config = new RestaurantConfig(1, 3, 1, 1, 1, 1, 1, 2, 10);
        var restaurant = new Restaurant(config);
        var stats = restaurant.getStatistics();
        var ready = new CountDownLatch(1);
        var releaseChefs = new CountDownLatch(1);
        restaurant.addWaiter(() -> {
            try {
                if (busy) {
                    restaurant.queue().put(new Order(1, 1, List.of(Dish.SOUP), System.nanoTime()));
                    stats.recordAcceptedOrder(1);
                    ready.countDown();
                    restaurant.queue().put(new Order(2, 1, List.of(Dish.PASTA), System.nanoTime()));
                    fail("Full queue accepted another order");
                }
                ready.countDown();
                Thread.sleep(5000);
            } catch (InterruptedException expected) {
                Thread.currentThread().interrupt();
            } finally {
                releaseChefs.countDown();
            }
        });
        for (int id = 1; id <= config.chefCount(); id++) {
            int chefId = id;
            restaurant.addChef(() -> {
                try {
                    if (busy) releaseChefs.await();
                    while (true) {
                        Order order = restaurant.queue().take();
                        if (order.isPoisonPill()) return;
                        stats.recordCompletedOrder(chefId, order.id(), order.dishes().size(),
                                System.nanoTime() - order.createdAtNanos(), 0);
                    }
                } catch (InterruptedException e) {
                    fail("Chef interrupted", e);
                }
            });
        }
        restaurant.start();
        try {
            assertTrue(ready.await(2, TimeUnit.SECONDS), "Waiter timeout");
        } finally {
            restaurant.close();
        }
        restaurant.close();
        var report = stats.snapshot();
        assertTrue(report.allCompleted());
        assertEquals(busy ? 1 : 0, report.completed());
        assertTrue(restaurant.elapsedNanos() >= restaurant.openNanos());
        assertTrue(restaurant.queue().isEmpty());
    }
}
