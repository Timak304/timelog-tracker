package fr.fonkisoft.productivity.timelogtracker;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class TimeLogUI {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private static JTextField timeField;
    private static JTextField taskField;
    private static JList<String> autoCompleteList;
    private static JWindow autoCompleteWindow;
    private static JLabel statusLabel;

    public static void createAndShow() {
        JFrame frame = new JFrame("Time Log Tracker");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());

        // Main panel
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        // Input row
        JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        inputPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        timeField = new JTextField(LocalTime.now().format(TIME_FMT), 6);
        timeField.setFont(new Font("Monospaced", Font.PLAIN, 14));
        timeField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.GRAY),
                new EmptyBorder(5, 8, 5, 8)
        ));
        setupTimeFieldKeys();

        JLabel taskLabel = new JLabel("Tâche :");
        taskLabel.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        taskField = new JTextField(40);
        taskField.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        taskField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.GRAY),
                new EmptyBorder(5, 8, 5, 8)
        ));

        inputPanel.add(timeField);
        inputPanel.add(taskLabel);
        inputPanel.add(taskField);

        // Autocomplete panel (floating window)
        autoCompleteList = new JList<>();
        autoCompleteList.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        autoCompleteList.setVisibleRowCount(5);
        autoCompleteWindow = new JWindow();
        autoCompleteWindow.add(new JScrollPane(autoCompleteList));
        autoCompleteWindow.setVisible(false);

        autoCompleteList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                // Fill task field on selection (arrow keys or click)
                if (autoCompleteList.getSelectedIndex() >= 0) {
                    taskField.setText(autoCompleteList.getSelectedValue());
                }
            }
        });

        // Status label
        statusLabel = new JLabel("");
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        statusLabel.setForeground(Color.GREEN);

        mainPanel.add(inputPanel);
        mainPanel.add(Box.createVerticalStrut(5));
        mainPanel.add(statusLabel);

        frame.add(mainPanel, BorderLayout.CENTER);

        // Autocomplete logic
        setupAutocomplete();

        // Reposition autocomplete when the task field moves (window resize)
        taskField.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentMoved(java.awt.event.ComponentEvent e) {
                if (autoCompleteWindow.isVisible()) {
                    showAutocomplete();
                }
            }
        });

        // Submit on Enter
        taskField.addActionListener(e -> submitEntry());
        timeField.addActionListener(e -> taskField.requestFocus());

        frame.setSize(750, 280);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        // Defer focus until the frame is realized
        SwingUtilities.invokeLater(taskField::requestFocusInWindow);
    }

    private static void setupTimeFieldKeys() {
        timeField.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyPressed(java.awt.event.KeyEvent e) {
                int increment = (e.isControlDown()) ? 10 : 1;
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_UP) {
                    e.consume();
                    adjustTime(increment);
                } else if (e.getKeyCode() == java.awt.event.KeyEvent.VK_DOWN) {
                    e.consume();
                    adjustTime(-increment);
                }
            }
        });
    }

    private static void adjustTime(int minutes) {
        String text = timeField.getText().trim();
        try {
            String timeStr = text.replace('h', ':');
            LocalTime time = LocalTime.parse(timeStr);
            time = time.plusMinutes(minutes);
            timeField.setText(time.format(TIME_FMT));
        } catch (Exception ex) {
            // Invalid time format, ignore
        }
    }

    private static void setupAutocomplete() {
        taskField.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyTyped(java.awt.event.KeyEvent e) {
                showAutocomplete();
            }

            @Override
            public void keyPressed(java.awt.event.KeyEvent e) {
                // Up/Down navigation
                if (autoCompleteWindow.isVisible()) {
                    if (e.getKeyCode() == java.awt.event.KeyEvent.VK_UP) {
                        e.consume();
                        int idx = autoCompleteList.getSelectedIndex();
                        if (idx < 0) idx = autoCompleteList.getModel().getSize() - 1;
                        else idx = Math.max(0, idx - 1);
                        autoCompleteList.setSelectedIndex(idx);
                        autoCompleteList.ensureIndexIsVisible(idx);
                    } else if (e.getKeyCode() == java.awt.event.KeyEvent.VK_DOWN) {
                        e.consume();
                        int idx = autoCompleteList.getSelectedIndex();
                        if (idx < 0) idx = 0;
                        else idx = Math.min(autoCompleteList.getModel().getSize() - 1, idx + 1);
                        autoCompleteList.setSelectedIndex(idx);
                        autoCompleteList.ensureIndexIsVisible(idx);
                    } else if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ESCAPE) {
                        autoCompleteWindow.setVisible(false);
                    }
                }
            }
        });

        // Click selection
        autoCompleteList.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                autoCompleteWindow.setVisible(false);
            }
        });

        // Show on focus
        taskField.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (taskField.getText().isEmpty() || taskField.getText().trim().isEmpty()) {
                    showAutocomplete();
                }
            }
        });
    }

    private static void showAutocomplete() {
        String prefix = taskField.getText();
        List<String> matches;

        if (prefix.isEmpty() || prefix.trim().isEmpty()) {
            // No text yet: show last 10 unique entries
            matches = LogStorage.getRecentTasks();
        } else {
            // Has text: match from last 5 days
            matches = LogStorage.getAutocompleteMatches(prefix);
        }

        if (matches.isEmpty()) {
            autoCompleteWindow.setVisible(false);
            return;
        }

        autoCompleteList.setListData(matches.toArray(new String[0]));
        autoCompleteList.setSelectedIndex(-1);

        // Position the window just below the task field using absolute coordinates
        Point screenPos = taskField.getLocationOnScreen();
        int x = screenPos.x;
        int y = screenPos.y + taskField.getHeight();
        int w = Math.max(500, taskField.getWidth());
        autoCompleteWindow.setBounds(x, y, w, 130);
        autoCompleteWindow.setVisible(true);
    }

    private static void submitEntry() {
        String timeStr = timeField.getText().trim();
        String task = taskField.getText().trim();

        if (task.isEmpty()) {
            statusLabel.setText("Veuillez saisir une tâche.");
            statusLabel.setForeground(Color.RED);
            return;
        }

        // Validate time
        LocalTime time;
        try {
            timeStr = timeStr.replace('h', ':');
            time = LocalTime.parse(timeStr);
        } catch (Exception ex) {
            statusLabel.setText("Format d'heure invalide. Utilisez HH:mm.");
            statusLabel.setForeground(Color.RED);
            return;
        }

        // Save
        LogStorage.saveEntry(time, task);

        statusLabel.setText("Tâche loggée à " + time.format(DateTimeFormatter.ofPattern("HH:mm")));
        statusLabel.setForeground(Color.GREEN);

        // Reset task field, keep time
        taskField.setText("");
        autoCompleteWindow.setVisible(false);
        taskField.requestFocus();

        // Close the application after logging
        System.exit(0);
    }
}
