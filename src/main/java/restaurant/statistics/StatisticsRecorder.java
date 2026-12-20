package restaurant.statistics;

public interface StatisticsRecorder {
    // A fast chef may report completion before the waiter reports acceptance.
    void recordAcceptedOrder(int orderId);

    void recordCompletedOrder(int chefId, int orderId, int dishCount,
                              long waitingTimeNanos, long cookingTimeNanos);
}
