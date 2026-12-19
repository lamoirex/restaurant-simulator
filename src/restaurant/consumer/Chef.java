package restaurant.consumer;

import restaurant.model.Dish;
import restaurant.model.Order;
import restaurant.statistics.StatisticsRecorder;

import java.util.concurrent.BlockingQueue;

public class Chef implements Runnable {

    private final int id;
    private final BlockingQueue<Order> queue;
    private final Kitchen kitchen;
    private final StatisticsRecorder statistics;

    public Chef(int id,
                BlockingQueue<Order> queue,
                Kitchen kitchen,
                StatisticsRecorder statistics) {

        this.id = id;
        this.queue = queue;
        this.kitchen = kitchen;
        this.statistics = statistics;
    }

    @Override
    public void run() {
        try {
            while (true) {
                Order order = queue.take();

                if (order.isPoisonPill()) {
                    break;
                }

                long waitingTime =
                        System.nanoTime() - order.createdAtNanos();

                long cookingTime = 0;

                System.out.printf(
                        "Повар %d начал готовить заказ №%d%n",
                        id, order.id()
                );

                for (Dish dish : order.dishes()) {
                    cookingTime += kitchen.cook(dish);
                }

                statistics.recordCompletedOrder(
                        id,
                        order.id(),
                        order.dishes().size(),
                        waitingTime,
                        cookingTime
                );

                System.out.printf(
                        "Повар %d выполнил заказ №%d%n",
                        id, order.id()
                );
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}