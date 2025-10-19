package com.example.todo.repo;

import com.example.todo.model.Priority;
import com.example.todo.model.TodoItem;
import com.example.todo.model.TodoStatus;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public class FileTodoRepository implements TodoRepository {
    private final Path dbPath;
    private final Gson gson;
    private final Type listType = new TypeToken<List<TodoItem>>(){}.getType();

    public FileTodoRepository(String dbFile) {
        this.dbPath = Paths.get(dbFile);
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        ensureFileExists();
    }

    private void ensureFileExists() {
        try {
            Path parent = dbPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (Files.notExists(dbPath)) {
                Files.writeString(dbPath, "[]", StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to initialize database file: " + dbPath, e);
        }
    }

    private synchronized List<TodoItem> readAll() {
        try {
            String json = Files.readString(dbPath, StandardCharsets.UTF_8);
            List<TodoItem> items = gson.fromJson(json, listType);
            return items == null ? new ArrayList<>() : items;
        } catch (IOException e) {
            throw new RuntimeException("Failed to read database file", e);
        }
    }

    private synchronized void writeAll(List<TodoItem> items) {
        try {
            String json = gson.toJson(items);
            Files.writeString(dbPath, json, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write database file", e);
        }
    }

    @Override
    public synchronized List<TodoItem> findAll() {
        return new ArrayList<>(readAll());
    }

    @Override
    public synchronized Optional<TodoItem> findById(String id) {
        return readAll().stream().filter(t -> Objects.equals(t.getId(), id)).findFirst();
    }

    @Override
    public synchronized TodoItem save(TodoItem item) {
        List<TodoItem> items = readAll();
        int idx = -1;
        for (int i = 0; i < items.size(); i++) {
            if (Objects.equals(items.get(i).getId(), item.getId())) { idx = i; break; }
        }
        if (idx >= 0) items.set(idx, item); else items.add(item);
        writeAll(items);
        return item;
    }

    @Override
    public synchronized boolean deleteById(String id) {
        List<TodoItem> items = readAll();
        boolean removed = items.removeIf(t -> Objects.equals(t.getId(), id));
        if (removed) writeAll(items);
        return removed;
    }

    // Convenience for creating new item
    public TodoItem create(String title, String note, Long dueAtMs, Long remindAtMs, Priority priority) {
        long now = System.currentTimeMillis();
        TodoItem item = new TodoItem(UUID.randomUUID().toString(), title, note, dueAtMs, remindAtMs,
                TodoStatus.PENDING, priority == null ? Priority.NORMAL : priority, now, now);
        return save(item);
    }
}
