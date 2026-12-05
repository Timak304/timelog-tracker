package fr.fonkisoft.productivity.timelogtracker;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public final class LogStorage {

    private LogStorage() {}

    private static Path logDir() {
        String appData = System.getenv("APPDATA");
        if (appData == null || appData.isBlank()) {
            appData = System.getProperty("user.home");
        }
        return Paths.get(appData, "timelogtracker");
    }

    static Path dayFile(LocalDate date) {
        return logDir().resolve(date.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")) + ".txt");
    }

    /**
     * Save a new log entry to today's file.
     */
    public static void saveEntry(LocalTime time, String task) {
        try {
            Files.createDirectories(logDir());
            Path file = dayFile(LocalDate.now());
            String line = String.format("%s %s%n", time.toString().substring(0, 5), task);
            Files.writeString(file, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Error saving entry: " + e.getMessage());
        }
    }

    /**
     * Read all entries from a log file.
     */
    public static List<LogEntry> readLog(File file) {
        try {
            return Files.lines(file.toPath(), StandardCharsets.UTF_8)
                    .filter(line -> !line.isBlank())
                    .map(LogEntry::of)
                    .toList();
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
            return List.of();
        }
    }

    /**
     * Get recent unique task names in reverse chronological order (last 10).
     */
    public static List<String> getRecentTasks() {
        try {
            Files.createDirectories(logDir());
            // Read all day files
            List<String> allTasks = Files.list(logDir())
                    .filter(p -> p.toString().endsWith(".txt"))
                    .flatMap(p -> {
                        try {
                            return Files.lines(p);
                        } catch (IOException e) {
                            return java.util.stream.Stream.empty();
                        }
                    })
                    .filter(line -> !line.isBlank())
                    .map(line -> {
                        int spaceIdx = line.indexOf(' ');
                        return spaceIdx > 0 ? line.substring(spaceIdx + 1).trim() : "";
                    })
                    .filter(t -> !t.isEmpty() && !t.toLowerCase().startsWith("pause") && !t.toLowerCase().startsWith("fin"))
                    .toList();

            // Return last 10 unique, in reverse chronological order
            java.util.LinkedHashSet<String> seen = new java.util.LinkedHashSet<>();
            for (int i = allTasks.size() - 1; i >= 0; i--) {
                seen.add(allTasks.get(i));
                if (seen.size() >= 10) break;
            }
            return new ArrayList<>(seen);
        } catch (Exception e) {
            return List.of();
        }
    }

    /**
     * Get autocomplete matches from the last 5 days.
     */
    public static List<String> getAutocompleteMatches(String prefix) {
        try {
            Files.createDirectories(logDir());
            LocalDate today = LocalDate.now();
            return Files.list(logDir())
                    .filter(p -> p.toString().endsWith(".txt"))
                    .filter(p -> {
                        try {
                            LocalDate fileDate = LocalDate.parse(
                                    p.getFileName().toString().replace(".txt", ""),
                                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd")
                            );
                            return java.time.temporal.ChronoUnit.DAYS.between(fileDate, today) <= 5;
                        } catch (Exception e) {
                            return false;
                        }
                    })
                    .flatMap(p -> {
                        try {
                            return Files.lines(p);
                        } catch (IOException e) {
                            return java.util.stream.Stream.empty();
                        }
                    })
                    .filter(line -> !line.isBlank())
                    .map(line -> {
                        int spaceIdx = line.indexOf(' ');
                        return spaceIdx > 0 ? line.substring(spaceIdx + 1).trim() : "";
                    })
                    .filter(t -> !t.isEmpty() && !t.toLowerCase().startsWith("pause") && !t.toLowerCase().startsWith("fin"))
                    .filter(t -> t.toLowerCase().startsWith(prefix.toLowerCase()))
                    .distinct()
                    .toList();
        } catch (Exception e) {
            return List.of();
        }
    }
}
