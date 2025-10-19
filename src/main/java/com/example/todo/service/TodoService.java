package com.example.todo.service;

import com.example.todo.model.Priority;
import com.example.todo.model.TodoItem;
import com.example.todo.model.TodoStatus;
import com.example.todo.repo.FileTodoRepository;
import com.example.todo.repo.TodoRepository;
import com.example.todo.scheduler.Reminder;
import com.example.todo.scheduler.ReminderScheduler;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class TodoService implements AutoCloseable {
    private final TodoRepository repository;
    private final ReminderScheduler scheduler;

    public TodoService(TodoRepository repository, ReminderScheduler scheduler) {
        this.repository = repository;
        this.scheduler = scheduler;
    }

    public TodoItem add(String title, String note, Long dueAtMs, Long remindAtMs, Priority priority) {
        if (!(repository instanceof FileTodoRepository fileRepo)) {
            // For simplicity, use FileTodoRepository methods if available
            throw new IllegalStateException("Repository must be FileTodoRepository for create()");
        }
        TodoItem item = fileRepo.create(title, note, dueAtMs, remindAtMs, priority);
        scheduleReminderIfNeeded(item);
        return item;
    }

    public List<TodoItem> list(boolean includeDone) {
        return repository.findAll().stream()
                .filter(t -> includeDone || t.getStatus() != TodoStatus.DONE)
                .sorted(Comparator.comparing(TodoItem::getStatus)
                        .thenComparing(TodoItem::getPriority)
                        .thenComparing(TodoItem::getDueAtEpochMs, Comparator.nullsLast(Long::compareTo))
                        .thenComparing(TodoItem::getCreatedAtEpochMs))
                .collect(Collectors.toList());
    }

    public Optional<TodoItem> markDone(String id) {
        Optional<TodoItem> opt = repository.findById(id);
        opt.ifPresent(item -> {
            item.setStatus(TodoStatus.DONE);
            item.setUpdatedAtEpochMs(System.currentTimeMillis());
            repository.save(item);
            scheduler.clearForTodoId(id);
        });
        return opt;
    }

    public boolean delete(String id) {
        scheduler.clearForTodoId(id);
        return repository.deleteById(id);
    }

    public Optional<TodoItem> setReminder(String id, Long remindAtMs) {
        Optional<TodoItem> opt = repository.findById(id);
        opt.ifPresent(item -> {
            item.setRemindAtEpochMs(remindAtMs);
            item.setUpdatedAtEpochMs(System.currentTimeMillis());
            repository.save(item);
            scheduler.clearForTodoId(id);
            scheduleReminderIfNeeded(item);
        });
        return opt;
    }

    private void scheduleReminderIfNeeded(TodoItem item) {
        if (item.getRemindAtEpochMs() != null && item.getStatus() != TodoStatus.DONE) {
            scheduler.schedule(new Reminder(item.getId(), item.getRemindAtEpochMs(), item.getTitle()));
        }
    }

    @Override
    public void close() {
        scheduler.close();
    }
}
