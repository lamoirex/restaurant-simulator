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
) {}
