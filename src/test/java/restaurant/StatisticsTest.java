package restaurant;

import java.util.ArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import restaurant.statistics.Statistics;

import static org.junit.jupiter.api.Assertions.*;

class StatisticsTest {
    private final Statistics stats = new Statistics(2);

    @Test
    void matchesOrderIdsEvenWhenCompletionArrivesFirst() {
        assertEquals(0, stats.snapshot().averageWaitNanos());
        stats.recordCompletedOrder(1, 1, 2, 10, 50);
        stats.recordAcceptedOrder(2);
        assertFalse(stats.snapshot().allCompleted());
        stats.recordAcceptedOrder(1);
        stats.recordCompletedOrder(1, 2, 1, 20, 25);
        var result = stats.snapshot();
        assertTrue(result.allCompleted());
        assertEquals(3, result.dishes());
        assertEquals(15, result.averageWaitNanos());
        assertEquals(20, result.maxWaitNanos());
        assertEquals(0, result.chefs().get(2).orders());
        assertEquals(75, result.chefs().get(1).utilizationPercent(100));
    }

    @Test
    void rejectsDuplicatesWithoutChangingTotals() {
        stats.recordAcceptedOrder(1);
        stats.recordCompletedOrder(1, 1, 2, 10, 50);
        var before = stats.snapshot();
        assertThrows(IllegalArgumentException.class, () -> stats.recordAcceptedOrder(1));
        assertThrows(IllegalArgumentException.class, () -> stats.recordCompletedOrder(1, 1, 1, 0, 0));
        assertEquals(before, stats.snapshot());
    }

    @Test
    @Timeout(10)
    void countsConcurrentOrders() throws Exception {
        var pool = Executors.newFixedThreadPool(8);
        var tasks = new ArrayList<Future<?>>();
        try {
            for (int i = 0; i < 8; i++) {
                int offset = 1 + i * 1000;
                tasks.add(pool.submit(() -> {
                    for (int id = offset; id < offset + 1000; id++) {
                        stats.recordAcceptedOrder(id);
                        stats.recordCompletedOrder(2, id, 1, 1, 1);
                    }
                }));
            }
            for (var task : tasks) task.get();
        } finally {
            pool.shutdownNow();
        }
        var result = stats.snapshot();
        assertTrue(result.allCompleted());
        assertEquals(8000, result.completed());
        assertEquals(8000, result.dishes());
    }
}
