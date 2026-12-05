package fr.fonkisoft.productivity.timelogtracker;

import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class LogAnalyzer {

    private static final LocalTime DEFAULT_END = LocalTime.of(18, 0);

    private LogAnalyzer() {}

    public record TaskResult(String task, Duration duration, double percentage) {}

    /**
     * Analyze a list of log entries and compute time per task.
     */
    public static List<TaskResult> analyze(List<LogEntry> entries) {
        if (entries.isEmpty()) {
            return List.of();
        }

        // Determine the effective end time
        LocalTime endTime = DEFAULT_END;
        LogEntry lastEntry = entries.get(entries.size() - 1);
        if (!lastEntry.isPauseOrEnd()) {
            endTime = DEFAULT_END;
        } else {
            endTime = lastEntry.time();
        }

        // Group consecutive entries into sessions
        Map<String, Duration> taskDuration = new LinkedHashMap<>();
        LocalTime currentTime = entries.get(0).time();
        String currentTask = entries.get(0).task();
        boolean inPause = false;

        for (int i = 1; i < entries.size(); i++) {
            LogEntry entry = entries.get(i);
            Duration span = Duration.between(currentTime, entry.time());

            if (entry.isPauseOrEnd()) {
                // If we were in a session, add the span
                if (!inPause) {
                    taskDuration.merge(currentTask, span, Duration::plus);
                }
                inPause = true;
                currentTime = entry.time();
            } else if (inPause) {
                // End of pause, start new session
                inPause = false;
                currentTask = entry.task();
                currentTime = entry.time();
            } else {
                // New task (or same task) — add span to previous task
                taskDuration.merge(currentTask, span, Duration::plus);
                currentTask = entry.task();
                currentTime = entry.time();
            }
        }

        // If still in a session at the end, add time until endTime
        if (!inPause) {
            Duration remaining = Duration.between(currentTime, endTime);
            if (remaining.compareTo(Duration.ZERO) > 0) {
                taskDuration.merge(currentTask, remaining, Duration::plus);
            }
        }

        // Calculate total time and percentages
        long totalSeconds = taskDuration.values().stream()
                .mapToLong(Duration::getSeconds)
                .sum();

        if (totalSeconds == 0) {
            return List.of();
        }

        return taskDuration.entrySet().stream()
                .map(e -> {
                    Duration dur = e.getValue();
                    double pct = (dur.getSeconds() * 100.0) / totalSeconds;
                    return new TaskResult(e.getKey(), dur, Math.round(pct * 10.0) / 10.0);
                })
                .sorted((a, b) -> Long.compare(b.duration().getSeconds(), a.duration().getSeconds()))
                .toList();
    }

    /**
     * Format and print analysis results to stdout.
     */
    public static void printResults(List<TaskResult> results, LocalDate date) {
        // Print date header
        if (date != null) {
            String dayName = date.format(DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy"));
            System.out.println(dayName);
        }

        Duration total = Duration.ZERO;
        for (TaskResult r : results) {
            total = total.plus(r.duration);
            String timeStr = formatDuration(r.duration());
            System.out.printf(" %6s %3.0f%% %s%n", timeStr, r.percentage(), r.task());
        }
        System.out.println();
        System.out.println("Total: " + formatDuration(total));
    }

    /**
     * Print timesheet mode: analyze each day of the week and show grand total.
     */
    public static void printTimesheet(LocalDate weekStart) {
        for (int i = 0; i < 7; i++) {
            LocalDate day = weekStart.plusDays(i);
            Path file = LogStorage.dayFile(day);
            if (java.nio.file.Files.exists(file)) {
                List<LogEntry> entries = LogStorage.readLog(file.toFile());
                if (!entries.isEmpty()) {
                    System.out.println(day.format(DateTimeFormatter.ofPattern("EEEE dd/MM/yyyy")));
                    List<TaskResult> results = analyze(entries);
                    Duration dayTotal = Duration.ZERO;
                    for (TaskResult r : results) {
                        dayTotal = dayTotal.plus(r.duration);
                        String timeStr = formatDuration(r.duration());
                        System.out.printf("  %6s %3.0f%% %s%n", timeStr, r.percentage(), r.task());
                    }
                    System.out.println();
                }
            }
        }
    }

    private static String formatDuration(Duration d) {
        long hours = d.toHours();
        long minutes = d.toMinutesPart();
        if (hours > 0 && minutes > 0) {
            return hours + "h" + String.format("%02d", minutes);
        }
        if (hours > 0) {
            return hours + "h00";
        }
        return String.valueOf(minutes);
    }
}
