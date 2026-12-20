package restaurant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import java.util.concurrent.TimeUnit;
import restaurant.config.RestaurantConfig;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(value = 45, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class IntegrationTest {
    @Test
    void completesAcceptedOrdersAfterClosing() throws InterruptedException {
        var config = new RestaurantConfig(1, 1, 1, 1, 1, 1, 500, 500, 5000);
        var restaurant = Main.createRestaurant(config);
        var statistics = restaurant.getStatistics();

        restaurant.start();
        try {
            // Close as soon as a real waiter has submitted work to the kitchen.
            long start = System.nanoTime();
            while (statistics.snapshot().accepted() == 0) {
                if (System.nanoTime() - start > TimeUnit.SECONDS.toNanos(5)) {
                    fail("No order accepted");
                }
                Thread.sleep(10);
            }
        } finally {
            restaurant.close();
        }

        var result = statistics.snapshot();
        var chef = result.chefs().get(1);
        assertTrue(result.allCompleted());
        assertTrue(result.completed() >= 1);
        assertTrue(restaurant.queue().isEmpty());
        assertEquals(result.completed(), chef.orders());
        assertTrue(chef.cookingNanos() > 0);
        assertTrue(result.dishes() >= result.completed());
        assertTrue(result.dishes() <= 3 * result.completed());
        assertFalse(restaurant.openFlag().get());
        assertTrue(chef.cookingNanos() <= restaurant.elapsedNanos());
    }
}
