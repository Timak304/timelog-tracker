package fr.fonkisoft.productivity.timelogtracker;

import java.time.LocalTime;

/**
 * Represents a single log entry with a time and optional task name.
 */
public record LogEntry(LocalTime time, String task) {

    /**
     * Parse a log line like "10h00 Réunion équipe" or "11h30 pause".
     */
    public static LogEntry of(String line) {
        line = line.trim();
        int spaceIdx = line.indexOf(' ');
        if (spaceIdx <= 0) {
            // No task name, just time
            return new LogEntry(parseTime(line), "");
        }
        String timeStr = line.substring(0, spaceIdx);
        String task = line.substring(spaceIdx + 1).trim();
        return new LogEntry(parseTime(timeStr), task);
    }

    private static LocalTime parseTime(String timeStr) {
        // Accept "10h00", "10h", "10:00" formats
        timeStr = timeStr.replace('h', ':');
        if (timeStr.length() == 4 && !timeStr.contains(":")) {
            // "1000" -> "10:00"
            timeStr = timeStr.substring(0, 2) + ":" + timeStr.substring(2);
        }
        return LocalTime.parse(timeStr);
    }

    /**
     * Check if this entry marks a pause or end marker.
     */
    public boolean isPauseOrEnd() {
        return task != null && !task.isEmpty()
                && (task.toLowerCase().startsWith("pause") || task.toLowerCase().startsWith("fin"));
    }
}
