package restaurant.statistics;

import java.util.Locale;

public final class ReportPrinter {
    private ReportPrinter() {}

    public static void print(Statistics.Snapshot data, long openNanos, long elapsedNanos) {
        System.out.printf(Locale.ROOT, """

                Итоги работы ресторана
                Приём заказов %.3f с | Всего %.3f с
                Принято %d | Выполнено %d | Блюд %d
                Ожидание в среднем %.3f с | Максимум %.3f с
                """, openNanos / 1e9, elapsedNanos / 1e9, data.accepted(), data.completed(),
                data.dishes(), data.averageWaitNanos() / 1e9, data.maxWaitNanos() / 1e9);
        data.chefs().forEach((id, chef) -> System.out.printf(Locale.ROOT,
                "Повар #%d | Заказов %d | Готовил %.3f с | Загрузка %.1f%%%n",
                id, chef.orders(), chef.cookingNanos() / 1e9, chef.utilizationPercent(elapsedNanos)));
        System.out.println(data.allCompleted() ? "Все принятые заказы выполнены."
                : "Ошибка! Списки принятых и выполненных заказов различаются.");
    }
}
