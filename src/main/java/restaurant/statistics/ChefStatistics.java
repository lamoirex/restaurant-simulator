package restaurant.statistics;

public record ChefStatistics(int orders, long cookingNanos) {
    public double utilizationPercent(long elapsedNanos) {
        return elapsedNanos == 0 ? 0 : 100.0 * cookingNanos / elapsedNanos;
    }
}
