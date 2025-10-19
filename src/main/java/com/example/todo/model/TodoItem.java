package com.example.todo.model;

import java.util.Objects;

public class TodoItem {
    private String id; // UUID string
    private String title;
    private String note;
    private Long dueAtEpochMs; // nullable
    private Long remindAtEpochMs; // nullable
    private TodoStatus status;
    private Priority priority;
    private long createdAtEpochMs;
    private long updatedAtEpochMs;

    public TodoItem() {}

    public TodoItem(String id, String title, String note, Long dueAtEpochMs, Long remindAtEpochMs,
                    TodoStatus status, Priority priority, long createdAtEpochMs, long updatedAtEpochMs) {
        this.id = id;
        this.title = title;
        this.note = note;
        this.dueAtEpochMs = dueAtEpochMs;
        this.remindAtEpochMs = remindAtEpochMs;
        this.status = status;
        this.priority = priority;
        this.createdAtEpochMs = createdAtEpochMs;
        this.updatedAtEpochMs = updatedAtEpochMs;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public Long getDueAtEpochMs() { return dueAtEpochMs; }
    public void setDueAtEpochMs(Long dueAtEpochMs) { this.dueAtEpochMs = dueAtEpochMs; }

    public Long getRemindAtEpochMs() { return remindAtEpochMs; }
    public void setRemindAtEpochMs(Long remindAtEpochMs) { this.remindAtEpochMs = remindAtEpochMs; }

    public TodoStatus getStatus() { return status; }
    public void setStatus(TodoStatus status) { this.status = status; }

    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }

    public long getCreatedAtEpochMs() { return createdAtEpochMs; }
    public void setCreatedAtEpochMs(long createdAtEpochMs) { this.createdAtEpochMs = createdAtEpochMs; }

    public long getUpdatedAtEpochMs() { return updatedAtEpochMs; }
    public void setUpdatedAtEpochMs(long updatedAtEpochMs) { this.updatedAtEpochMs = updatedAtEpochMs; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TodoItem todoItem = (TodoItem) o;
        return Objects.equals(id, todoItem.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
