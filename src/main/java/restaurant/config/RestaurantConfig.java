package restaurant.config;

public record RestaurantConfig(
        int waiterCount,
        int chefCount,
        int queueCapacity,
        int ovenCount,
        int stoveCount,
        int grillCount,
        long minOrderIntervalMs,
        long maxOrderIntervalMs,
        long simulationDurationMs
) {
    public RestaurantConfig {
        if (waiterCount < 1 || chefCount < 1 || queueCapacity < 1) {
            throw new IllegalArgumentException("Нужны официанты, повара и хотя бы одно место в очереди");
        }
        if (ovenCount < 1 || stoveCount < 1 || grillCount < 1) {
            throw new IllegalArgumentException("Нужен хотя бы один прибор каждого типа");
        }
        if (minOrderIntervalMs < 1 || maxOrderIntervalMs < minOrderIntervalMs
                || simulationDurationMs < 1) {
            throw new IllegalArgumentException("Проверьте длительность и границы интервала заказов");
        }
    }

    public static RestaurantConfig defaults() {
        return new RestaurantConfig(3, 2, 10, 1, 2, 1, 1000, 3000, 30000);
    }
}
