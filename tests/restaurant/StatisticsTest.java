package restaurant;

import restaurant.statistics.Statistics;

public class StatisticsTest {
    public static void main(String[] args) throws InterruptedException {
        var stats = new Statistics(2);
        if (stats.snapshot().averageWaitNanos() != 0) throw new AssertionError();
        stats.recordCompletedOrder(1, 1, 2, 10, 50);
        stats.recordAcceptedOrder(2);
        if (stats.snapshot().allCompleted()) throw new AssertionError("Mismatched IDs");
        stats.recordAcceptedOrder(1);
        stats.recordCompletedOrder(1, 2, 1, 20, 25);
        var s = stats.snapshot();
        if (!s.allCompleted() || s.dishes() != 3 || s.averageWaitNanos() != 15
                || s.maxWaitNanos() != 20 || s.chefs().get(2).orders() != 0
                || s.chefs().get(1).utilizationPercent(100) != 75) {
            throw new AssertionError(s);
        }
        try {
            stats.recordCompletedOrder(1, 2, 1, 0, 0);
            throw new AssertionError("Duplicate completion accepted");
        } catch (IllegalArgumentException expected) {
            // The totals must stay unchanged.
        }
        Thread[] threads = new Thread[8];
        for (int i = 0; i < threads.length; i++) {
            int offset = 3 + i * 1000;
            threads[i] = new Thread(() -> {
                for (int id = offset; id < offset + 1000; id++) {
                    stats.recordAcceptedOrder(id);
                    stats.recordCompletedOrder(2, id, 1, 1, 1);
                }
            });
            threads[i].start();
        }
        for (Thread thread : threads) thread.join();
        var result = stats.snapshot();
        if (!result.allCompleted() || result.completed() != 8002 || result.dishes() != 8003) {
            throw new AssertionError(result);
        }
        System.out.println("StatisticsTest OK");
    }
}
