package restaurant.config;

import java.util.Scanner;

public final class ConsoleConfig {
    private ConsoleConfig() {}

    public static RestaurantConfig read(Scanner input) {
        while (true) {
            try {
                return new RestaurantConfig(
                        number(input, "Официанты"), number(input, "Повара"),
                        number(input, "Вместимость очереди"), number(input, "Печи"),
                        number(input, "Плиты"), number(input, "Грили"),
                        number(input, "Минимальный интервал заказов (мс)"),
                        number(input, "Максимальный интервал заказов (мс)"),
                        number(input, "Длительность приёма заказов (мс)"));
            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage() + ". Введите настройки заново.");
            }
        }
    }

    private static int number(Scanner input, String label) {
        while (true) {
            System.out.print(label + " > ");
            if (!input.hasNextLine()) {
                throw new IllegalStateException("Ввод прерван");
            }
            try {
                int value = Integer.parseInt(input.nextLine().trim());
                if (value > 0) {
                    return value;
                }
            } catch (NumberFormatException ignored) {
                // Repeat only this prompt.
            }
            System.out.println("Введите положительное целое число.");
        }
    }
}
