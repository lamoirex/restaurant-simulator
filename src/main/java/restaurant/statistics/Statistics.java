package restaurant.statistics;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class Statistics implements StatisticsRecorder {
    private final Set<Integer> accepted = new HashSet<>();
    private final Set<Integer> completed = new HashSet<>();
    private final Map<Integer, ChefStatistics> chefs = new TreeMap<>();
    private long totalWait;
    private long maxWait;
    private long dishes;

    public Statistics(int chefCount) {
        for (int id = 1; id <= chefCount; id++) {
            chefs.put(id, new ChefStatistics(0, 0));
        }
    }

    @Override
    public synchronized void recordAcceptedOrder(int orderId) {
        if (orderId <= 0 || !accepted.add(orderId)) {
            throw new IllegalArgumentException("Некорректный или повторный заказ " + orderId);
        }
    }

    @Override
    public synchronized void recordCompletedOrder(int chefId, int orderId, int dishCount,
                                                   long waitingTimeNanos, long cookingTimeNanos) {
        ChefStatistics chef = chefs.get(chefId);
        if (chef == null || orderId <= 0 || dishCount <= 0
                || waitingTimeNanos < 0 || cookingTimeNanos < 0 || !completed.add(orderId)) {
            throw new IllegalArgumentException("Ошибка завершения заказа " + orderId);
        }
        dishes += dishCount;
        totalWait += waitingTimeNanos;
        maxWait = Math.max(maxWait, waitingTimeNanos);
        chefs.put(chefId, new ChefStatistics(chef.orders() + 1, chef.cookingNanos() + cookingTimeNanos));
    }

    public synchronized Snapshot snapshot() {
        double average = completed.isEmpty() ? 0 : (double) totalWait / completed.size();
        return new Snapshot(accepted.size(), completed.size(), dishes, average, maxWait,
                accepted.equals(completed), new TreeMap<>(chefs));
    }

    public record Snapshot(int accepted, int completed, long dishes, double averageWaitNanos,
                           long maxWaitNanos, boolean allCompleted, Map<Integer, ChefStatistics> chefs) {}
}
