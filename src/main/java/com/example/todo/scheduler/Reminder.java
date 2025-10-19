package com.example.todo.scheduler;

public record Reminder(String todoId, long remindAtEpochMs, String title) {}
