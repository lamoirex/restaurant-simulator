package restaurant.simulation;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import restaurant.config.RestaurantConfig;
import restaurant.model.Order;
import restaurant.statistics.Statistics;

/** One simulation. Only the controlling thread registers workers, starts and closes it. */
public final class Restaurant {
    private final RestaurantConfig config;
    private final BlockingQueue<Order> queue;
    private final Statistics statistics;
    private final AtomicBoolean open = new AtomicBoolean();
    private final AtomicReference<Throwable> failure = new AtomicReference<>();
    private final List<Thread> waiters = new ArrayList<>();
    private final List<Thread> chefs = new ArrayList<>();
    private boolean started;
    private long startTime;
    private long openNanos;
    private long elapsedNanos;

    public Restaurant(RestaurantConfig config) {
        this.config = config;
        queue = new ArrayBlockingQueue<>(config.queueCapacity());
        statistics = new Statistics(config.chefCount());
    }

    public BlockingQueue<Order> queue() { return queue; }
    public AtomicBoolean openFlag() { return open; }
    public Statistics getStatistics() { return statistics; }
    public long openNanos() { return openNanos; }
    public long elapsedNanos() { return elapsedNanos; }

    public void addWaiter(Runnable waiter) {
        register(waiters, waiter, "Waiter-");
    }

    public void addChef(Runnable chef) {
        register(chefs, chef, "Chef-");
    }

    private void register(List<Thread> team, Runnable worker, String prefix) {
        if (started) throw new IllegalStateException("Состав уже утверждён");
        Thread thread = new Thread(worker, prefix + (team.size() + 1));
        thread.setUncaughtExceptionHandler((t, error) -> failure.compareAndSet(null, error));
        team.add(thread);
    }

    public void start() {
        if (started || waiters.size() != config.waiterCount() || chefs.size() != config.chefCount()) {
            throw new IllegalStateException("Проверьте состав смены и состояние ресторана");
        }
        started = true;
        startTime = System.nanoTime();
        open.set(true);
        chefs.forEach(Thread::start);
        waiters.forEach(Thread::start);
    }

    public void run() throws InterruptedException {
        start();
        try {
            Thread.sleep(config.simulationDurationMs());
        } finally {
            close();
        }
    }

    public void close() throws InterruptedException {
        if (!open.getAndSet(false)) return;
        openNanos = System.nanoTime() - startTime;
        waiters.forEach(Thread::interrupt);
        System.out.println("Приём заказов завершён. Ожидаем завершения работы кухни.");
        boolean interrupted = joinAll(waiters);

        // Only the controller writes to the FIFO now. Never drop a signal on interruption.
        for (int i = 0; i < chefs.size();) {
            if (chefs.stream().noneMatch(Thread::isAlive)) break;
            try {
                if (queue.offer(Order.POISON_PILL, 100, java.util.concurrent.TimeUnit.MILLISECONDS)) {
                    i++;
                }
            } catch (InterruptedException e) {
                interrupted = true;
            }
        }
        interrupted |= joinAll(chefs);
        elapsedNanos = System.nanoTime() - startTime;
        if (interrupted) throw new InterruptedException("Завершение смены прервано");
        if (failure.get() != null) throw new IllegalStateException("Ошибка сотрудника", failure.get());
        if (!queue.isEmpty() || !statistics.snapshot().allCompleted()) {
            throw new IllegalStateException("Смена завершена с необработанными заказами");
        }
    }

    private static boolean joinAll(List<Thread> team) {
        boolean interrupted = false;
        for (Thread thread : team) {
            while (thread.isAlive()) {
                try {
                    thread.join();
                } catch (InterruptedException e) {
                    interrupted = true;
                }
            }
        }
        return interrupted;
    }
}
