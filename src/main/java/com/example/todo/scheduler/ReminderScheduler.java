package com.example.todo.scheduler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class ReminderScheduler implements AutoCloseable {
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "todo-reminder");
        t.setDaemon(true);
        return t;
    });

    private final PriorityQueue<Reminder> queue = new PriorityQueue<>(Comparator.comparingLong(Reminder::remindAtEpochMs));
    private Consumer<Reminder> callback;

    public synchronized void setCallback(Consumer<Reminder> callback) {
        this.callback = callback;
    }

    public synchronized void schedule(Reminder reminder) {
        queue.offer(reminder);
        rearm();
    }

    public synchronized void clearForTodoId(String todoId) {
        queue.removeIf(r -> Objects.equals(r.todoId(), todoId));
        rearm();
    }

    public synchronized List<Reminder> getAllScheduled() {
        return new ArrayList<>(queue);
    }

    private long currentDelayMs() {
        if (queue.isEmpty()) return -1;
        long now = System.currentTimeMillis();
        long diff = Math.max(0, queue.peek().remindAtEpochMs() - now);
        return diff;
    }

    private void rearm() {
        // No-op: background polling loop handles timing; no executor restart needed
    }

    public ReminderScheduler() {
        executor.scheduleAtFixedRate(() -> {
            Reminder toFire = null;
            synchronized (this) {
                long now = System.currentTimeMillis();
                if (!queue.isEmpty() && queue.peek().remindAtEpochMs() <= now) {
                    toFire = queue.poll();
                }
            }
            if (toFire != null && callback != null) {
                try {
                    callback.accept(toFire);
                } catch (Throwable ignored) { }
            }
        }, 200, 200, TimeUnit.MILLISECONDS);
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
