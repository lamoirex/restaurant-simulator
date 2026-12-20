package restaurant;

import java.util.concurrent.TimeUnit;
import restaurant.config.RestaurantConfig;

public class IntegrationTest {
    public static void main(String[] args) throws InterruptedException {
        var config = new RestaurantConfig(1, 1, 1, 1, 1, 1, 500, 500, 5000);
        var restaurant = Main.createRestaurant(config);
        var statistics = restaurant.getStatistics();

        restaurant.start();
        try {
            // Close as soon as a real waiter has submitted work to the kitchen.
            long start = System.nanoTime();
            while (statistics.snapshot().accepted() == 0) {
                if (System.nanoTime() - start > TimeUnit.SECONDS.toNanos(5)) {
                    throw new AssertionError("No order accepted");
                }
                Thread.sleep(10);
            }
        } finally {
            restaurant.close();
        }

        var result = statistics.snapshot();
        var chef = result.chefs().get(1);
        if (!result.allCompleted() || result.completed() < 1 || !restaurant.queue().isEmpty()
                || chef.orders() != result.completed() || chef.cookingNanos() <= 0
                || result.dishes() < result.completed() || result.dishes() > 3 * result.completed()
                || restaurant.openFlag().get() || chef.cookingNanos() > restaurant.elapsedNanos()) {
            throw new AssertionError(result);
        }
        System.out.println("IntegrationTest OK");
    }
}
