package restaurant;

import java.util.Scanner;
import restaurant.config.ConsoleConfig;
import restaurant.config.RestaurantConfig;
import restaurant.simulation.EventLog;
import restaurant.consumer.Chef;
import restaurant.consumer.Kitchen;
import restaurant.producer.OrderGenerator;
import restaurant.producer.Waiter;
import restaurant.simulation.Restaurant;
import restaurant.statistics.ReportPrinter;

public class Main {
    public static void main(String[] args) {
        if (args.length > 1 || (args.length == 1 && !"--custom".equals(args[0]))) {
            System.err.println("java restaurant.Main [--custom]");
            return;
        }
        try {
            RestaurantConfig config = args.length == 0 ? RestaurantConfig.defaults()
                    : ConsoleConfig.read(new Scanner(System.in));
            Restaurant restaurant = createRestaurant(config);
            EventLog.log("Ресторан открыт. Официантов %d | Поваров %d | Очередь до %d | Приём %d мс",
                    config.waiterCount(), config.chefCount(), config.queueCapacity(), config.simulationDurationMs());
            restaurant.run();
            ReportPrinter.print(restaurant.getStatistics().snapshot(), restaurant.openNanos(), restaurant.elapsedNanos());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Симуляция прервана.");
        }
    }

    static Restaurant createRestaurant(RestaurantConfig config) {
        Restaurant restaurant = new Restaurant(config);
        var statistics = restaurant.getStatistics();
        var generator = new OrderGenerator();
        var kitchen = new Kitchen(config);
        for (int id = 1; id <= config.waiterCount(); id++) {
            restaurant.addWaiter(new Waiter(id, restaurant.queue(), generator,
                    restaurant.openFlag(), config, statistics));
        }
        for (int id = 1; id <= config.chefCount(); id++) {
            restaurant.addChef(new Chef(id, restaurant.queue(), kitchen, statistics));
        }
        return restaurant;
    }
}
