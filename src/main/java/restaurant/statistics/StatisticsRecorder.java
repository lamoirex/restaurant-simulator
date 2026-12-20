package restaurant.statistics;

public interface StatisticsRecorder {
    void recordAcceptedOrder(int orderId);

    void recordCompletedOrder(int chefId, int orderId, int dishCount,
                              long waitingTimeNanos, long cookingTimeNanos);
}
