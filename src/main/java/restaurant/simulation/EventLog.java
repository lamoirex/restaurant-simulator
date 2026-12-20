package restaurant.simulation;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class EventLog {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    private EventLog() {}

    public static synchronized void log(String format, Object... args) {
        String time = LocalTime.now().format(CLOCK);
        System.out.println("[" + time + "] " + String.format(Locale.ROOT, format, args));
    }
}
