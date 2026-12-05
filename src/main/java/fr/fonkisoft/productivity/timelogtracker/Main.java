package fr.fonkisoft.productivity.timelogtracker;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

public class Main {

    private Main() {}

    public static void main(String[] args) {
        if (args.length > 0) {
            // Check for -fdt (and permutations) timesheet mode
            String fdtWeek = null;
            List<String> fileArgs = new ArrayList<>();
            for (String arg : args) {
                if (arg.startsWith("-")) {
                    String afterDash = arg.substring(1).toLowerCase();
                    // Check if argument contains all of f, d, t in any order
                    if (afterDash.contains("f") && afterDash.contains("d") && afterDash.contains("t")) {
                        // Extract suffix after the letters f, d, t
                        String suffix = afterDash.replaceAll("[fdt]", "");
                        if (suffix.isEmpty()) {
                            fdtWeek = "current";
                        } else if (suffix.matches("[+-]\\d+")) {
                            fdtWeek = "offset:" + Integer.parseInt(suffix);
                        } else {
                            try {
                                LocalDate.parse(suffix, DateTimeFormatter.ISO_LOCAL_DATE);
                                fdtWeek = "date:" + suffix;
                            } catch (DateTimeParseException e) {
                                fileArgs.add(arg);
                            }
                        }
                        continue;
                    }
                }
                fileArgs.add(arg);
            }

            if (fdtWeek != null) {
                // Timesheet mode: analyze all files of a week
                LocalDate reference = LocalDate.now();
                if (fdtWeek.startsWith("date:")) {
                    reference = LocalDate.parse(fdtWeek.substring(5), DateTimeFormatter.ISO_LOCAL_DATE);
                } else if (fdtWeek.startsWith("offset:")) {
                    int offset = Integer.parseInt(fdtWeek.substring(7));
                    reference = reference.plusWeeks(offset);
                }
                LocalDate weekStart = reference.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY));
                LogAnalyzer.printTimesheet(weekStart);
                fileArgs.clear();
                for (int i = 0; i < 7; i++) {
                    LocalDate day = weekStart.plusDays(i);
                    File file = LogStorage.dayFile(day).toFile();
                    if (file.exists()) {
                        fileArgs.add(file.getAbsolutePath());
                    }
                }
            }

            // Analyze provided log files
            List<LogEntry> entries = new ArrayList<>();
            for (String filePath : fileArgs) {
                File file = new File(filePath);
                if (!file.exists()) {
                    System.err.println("File not found: " + filePath);
                    continue;
                }
                entries.addAll(LogStorage.readLog(file));
            }
            LocalDate fileDate = fileArgs.isEmpty() ? LocalDate.now() : LocalDate.parse(
                    new File(fileArgs.get(0)).getName().replace(".txt", ""),
                    DateTimeFormatter.ofPattern("yyyy-MM-dd")
            );
            if (fileArgs.size() > 1) {
                fileDate = null;
            }
            List<LogAnalyzer.TaskResult> results = LogAnalyzer.analyze(entries);
            LogAnalyzer.printResults(results, fileDate);
        } else {
            // Open the logging UI
            SwingUtilities.invokeLater(TimeLogUI::createAndShow);
        }
    }
}
