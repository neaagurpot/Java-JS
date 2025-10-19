package com.example.todo.cli;

import com.example.todo.model.Priority;
import com.example.todo.model.TodoItem;
import com.example.todo.repo.FileTodoRepository;
import com.example.todo.scheduler.Reminder;
import com.example.todo.scheduler.ReminderScheduler;
import com.example.todo.service.TodoService;
import com.example.todo.util.DateTimeUtil;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Mixin;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;

@Command(name = "todo", mixinStandardHelpOptions = true, version = "1.0",
        description = "To-Do list manager with reminders",
        subcommands = {TodoApp.Add.class, TodoApp.ListCmd.class, TodoApp.Done.class, TodoApp.Delete.class, TodoApp.Remind.class, TodoApp.Serve.class})
public class TodoApp implements Callable<Integer> {

    @Option(names = {"-d", "--db"}, description = "Path to DB file", defaultValue = "data/todos.json")
    String dbPath;

    public static void main(String[] args) {
        int exitCode = new CommandLine(new TodoApp()).execute(args);
        System.exit(exitCode);
    }

    @Override
    public Integer call() {
        new CommandLine(this).usage(System.out);
        return 0;
    }

    static ReminderScheduler buildScheduler() {
        ReminderScheduler scheduler = new ReminderScheduler();
        scheduler.setCallback(rem -> {
            System.out.printf("\n[REMINDER] (%s) %s\n> ", rem.todoId(), rem.title());
            System.out.flush();
        });
        return scheduler;
    }

    static TodoService buildService(String dbPath, ReminderScheduler scheduler) {
        return new TodoService(new FileTodoRepository(dbPath), scheduler);
    }

    static abstract class BaseCmd {
        @Mixin
        SharedOptions sharedOptions;

        protected TodoService service(ReminderScheduler scheduler) {
            return buildService(sharedOptions.dbPath, scheduler);
        }
    }

    static class SharedOptions {
        @Option(names = {"-d", "--db"}, description = "Path to DB file", defaultValue = "data/todos.json")
        String dbPath;
    }

    @Command(name = "add", description = "Add a new todo")
    static class Add extends BaseCmd implements Callable<Integer> {
        @Option(names = {"-t", "--title"}, required = true, description = "Title")
        String title;
        @Option(names = {"-n", "--note"}, description = "Note")
        String note;
        @Option(names = {"--due"}, description = "Due date/time (e.g., 2025-10-20 18:00 or 2d)")
        String due;
        @Option(names = {"-r", "--remind"}, description = "Reminder time (e.g., 30m, 2025-10-20 17:30)")
        String remind;
        @Option(names = {"-p", "--priority"}, description = "Priority: ${COMPLETION-CANDIDATES}", defaultValue = "NORMAL")
        Priority priority;

        @Override
        public Integer call() {
            Long dueMs = due == null ? null : DateTimeUtil.parseToEpochMillis(due);
            Long remindMs = remind == null ? null : DateTimeUtil.parseToEpochMillis(remind);
            try (ReminderScheduler scheduler = buildScheduler(); TodoService service = service(scheduler)) {
                TodoItem item = service.add(title, note, dueMs, remindMs, priority);
                System.out.printf("Added %s: %s\n", item.getId(), item.getTitle());
            }
            return 0;
        }
    }

    @Command(name = "list", description = "List todos")
    static class ListCmd extends BaseCmd implements Callable<Integer> {
        @Option(names = {"--all"}, description = "Include DONE items")
        boolean includeDone;

        @Override
        public Integer call() {
            try (ReminderScheduler scheduler = buildScheduler(); TodoService service = service(scheduler)) {
                List<TodoItem> list = service.list(includeDone);
                if (list.isEmpty()) {
                    System.out.println("No todos.");
                    return 0;
                }
                System.out.printf("%s\t%-6s\t%-5s\t%-16s\t%s\n", "ID", "STAT", "PRIO", "DUE", "TITLE");
                for (TodoItem t : list) {
                    String dueStr = t.getDueAtEpochMs() == null ? "-" : com.example.todo.util.DateTimeUtil.formatEpochMillis(t.getDueAtEpochMs());
                    System.out.printf("%s\t%-6s\t%-5s\t%-16s\t%s\n", t.getId().substring(0,8), t.getStatus(), t.getPriority(), dueStr, t.getTitle());
                }
            }
            return 0;
        }
    }

    @Command(name = "done", description = "Mark a todo done")
    static class Done extends BaseCmd implements Callable<Integer> {
        @Parameters(paramLabel = "ID", description = "Todo ID (prefix accepted)")
        String idPrefix;

        @Override
        public Integer call() {
            try (ReminderScheduler scheduler = buildScheduler(); TodoService service = service(scheduler)) {
                Optional<TodoItem> item = findByPrefix(service, idPrefix);
                if (item.isEmpty()) { System.err.println("Not found"); return 1; }
                service.markDone(item.get().getId());
                System.out.println("Marked done");
            }
            return 0;
        }
    }

    @Command(name = "delete", description = "Delete a todo")
    static class Delete extends BaseCmd implements Callable<Integer> {
        @Parameters(paramLabel = "ID", description = "Todo ID (prefix accepted)")
        String idPrefix;

        @Override
        public Integer call() {
            try (ReminderScheduler scheduler = buildScheduler(); TodoService service = service(scheduler)) {
                Optional<TodoItem> item = findByPrefix(service, idPrefix);
                if (item.isEmpty()) { System.err.println("Not found"); return 1; }
                boolean ok = service.delete(item.get().getId());
                System.out.println(ok ? "Deleted" : "Not found");
            }
            return 0;
        }
    }

    @Command(name = "remind", description = "Set or update a reminder")
    static class Remind extends BaseCmd implements Callable<Integer> {
        @Parameters(paramLabel = "ID", description = "Todo ID (prefix accepted)")
        String idPrefix;
        @Option(names = {"-r", "--remind"}, required = true, description = "Reminder time (e.g., 45m, 2025-10-20 17:30)")
        String remind;

        @Override
        public Integer call() {
            Long remindMs = DateTimeUtil.parseToEpochMillis(remind);
            try (ReminderScheduler scheduler = buildScheduler(); TodoService service = service(scheduler)) {
                Optional<TodoItem> item = findByPrefix(service, idPrefix);
                if (item.isEmpty()) { System.err.println("Not found"); return 1; }
                service.setReminder(item.get().getId(), remindMs);
                System.out.println("Reminder set");
            }
            return 0;
        }
    }

    @Command(name = "serve", description = "Run reminder loop and print reminders as they trigger")
    static class Serve extends BaseCmd implements Callable<Integer> {
        @Override
        public Integer call() {
            try (ReminderScheduler scheduler = buildScheduler(); TodoService service = service(scheduler)) {
                System.out.println("Serving reminders. Press Ctrl+C to exit.");
                // Preload future reminders
                for (TodoItem t : service.list(true)) {
                    if (t.getRemindAtEpochMs() != null) {
                        scheduler.schedule(new Reminder(t.getId(), t.getRemindAtEpochMs(), t.getTitle()));
                    }
                }
                // Keep alive
                try { Thread.sleep(Long.MAX_VALUE); } catch (InterruptedException ignored) {}
            }
            return 0;
        }
    }

    static Optional<TodoItem> findByPrefix(TodoService service, String prefix) {
        List<TodoItem> all = service.list(true);
        return all.stream().filter(t -> t.getId().startsWith(prefix)).findFirst();
    }
}
