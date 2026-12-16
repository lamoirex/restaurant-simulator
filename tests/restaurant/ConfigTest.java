package restaurant;

import java.util.Scanner;
import restaurant.config.ConsoleConfig;
import restaurant.config.RestaurantConfig;

public class ConfigTest {
    public static void main(String[] args) {
        String input = "abc\n0\n3\n2\n10\n1\n2\n1\n1000\n3000\n30000\n";
        if (!ConsoleConfig.read(new Scanner(input)).equals(RestaurantConfig.defaults())) {
            throw new AssertionError("Input recovery failed");
        }
        reject(0, 1, 1, 1, 2);
        reject(1, 0, 1, 1, 2);
        reject(1, 1, 0, 1, 2);
        reject(1, 1, 1, 3, 2);
        System.out.println("ConfigTest OK");
    }

    private static void reject(int chefs, int queue, int ovens, int min, int max) {
        try {
            new RestaurantConfig(1, chefs, queue, ovens, 1, 1, min, max, 1);
            throw new AssertionError("Invalid configuration accepted");
        } catch (IllegalArgumentException expected) {
            // Expected validation failure.
        }
    }
}
