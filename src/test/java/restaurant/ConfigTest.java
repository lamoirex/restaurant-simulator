package restaurant;

import java.util.Scanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import restaurant.config.ConsoleConfig;
import restaurant.config.RestaurantConfig;

import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {
    @Test
    void retriesInvalidInput() {
        String input = "abc\n0\n3\n2\n10\n1\n2\n1\n1000\n3000\n30000\n";
        assertEquals(RestaurantConfig.defaults(), ConsoleConfig.read(new Scanner(input)));
    }

    @ParameterizedTest
    @CsvSource({"0,1,1,1,2", "1,0,1,1,2", "1,1,0,1,2", "1,1,1,3,2"})
    void rejectsInvalidSettings(int chefs, int queue, int ovens, int min, int max) {
        assertThrows(IllegalArgumentException.class,
                () -> new RestaurantConfig(1, chefs, queue, ovens, 1, 1, min, max, 1));
    }
}
