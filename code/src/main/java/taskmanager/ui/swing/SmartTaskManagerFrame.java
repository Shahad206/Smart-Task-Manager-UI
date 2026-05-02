package taskmanager.ui.swing;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.UUID;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import reactor.core.scheduler.Schedulers;
import taskmanager.api.SchedulePlanner;
import taskmanager.api.TaskManager;
import taskmanager.api.TaskService;
import taskmanager.impl.DefaultTaskManager;
import taskmanager.model.ScheduleRecommendation;
import taskmanager.model.Task;

public class SmartTaskManagerFrame extends JFrame {

    // Core Services 
    private final TaskService taskService;
    private final SchedulePlanner schedulePlanner;
    private final TaskManager taskManager;

    // UI Components 
    private final JTable taskTable;
    private final DefaultTableModel tableModel;
    private final JLabel statusLabel;

    // Constants
    private static final String[] COLUMNS = {"ID", "Title", "Due Time", "Weather Sensitive", "Status"};
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public SmartTaskManagerFrame(TaskManager taskManager) {
        this.taskManager = taskManager;

        if (taskManager instanceof DefaultTaskManager dtm) {
            this.taskService = dtm.getTaskService();
        } else {
            throw new IllegalArgumentException("Unsupported TaskManager implementation");
        }

        this.schedulePlanner = taskManager.getPlanner();

        // Window Setup 
        setTitle("Smart Task Manager");
        setSize(850, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Table 
        tableModel = new DefaultTableModel(COLUMNS, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        taskTable = new JTable(tableModel);
        add(new JScrollPane(taskTable), BorderLayout.CENTER);

        //  Buttons 
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton addBtn = new JButton("Add Task");
        JButton editBtn = new JButton("Edit Task");
        JButton deleteBtn = new JButton("Delete Task");
        JButton weatherBtn = new JButton("Update Weather");
        JButton suggestBtn = new JButton("Suggest Schedule");

        editBtn.setEnabled(false);
        deleteBtn.setEnabled(false);
        weatherBtn.setEnabled(false);

        buttonPanel.add(addBtn);
        buttonPanel.add(editBtn);
        buttonPanel.add(deleteBtn);
        buttonPanel.add(weatherBtn);
        buttonPanel.add(suggestBtn);

        add(buttonPanel, BorderLayout.SOUTH);

        // Status Bar 
        statusLabel = new JLabel(" Ready");
        statusLabel.setBorder(BorderFactory.createEtchedBorder());
        add(statusLabel, BorderLayout.NORTH);

        // Listeners 
        taskTable.getSelectionModel().addListSelectionListener(e -> {
            boolean selected = taskTable.getSelectedRow() >= 0;
            editBtn.setEnabled(selected);
            deleteBtn.setEnabled(selected);
            weatherBtn.setEnabled(selected);
        });

        addBtn.addActionListener(e -> openTaskDialog(null));
        editBtn.addActionListener(e -> editSelectedTask());
        deleteBtn.addActionListener(e -> deleteSelectedTask());
        weatherBtn.addActionListener(e -> updateWeatherForSelectedTask());
        suggestBtn.addActionListener(e -> suggestSchedule());

        // Load Tasks 
        loadTasksAsync();
    }

    
    //Helper Methods
    

    private void runOnUi(Runnable action) {
        SwingUtilities.invokeLater(action);
    }

    private String getSelectedTaskId() {
        int row = taskTable.getSelectedRow();
        return row >= 0 ? (String) tableModel.getValueAt(row, 0) : null;
    }

    
    //Load & Display Tasks
    
    private void loadTasksAsync() {
        taskService.findAllTasksAsList()
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(tasks -> runOnUi(() -> populateTable(tasks)));
    }

    private void populateTable(List<Task> tasks) {
        tableModel.setRowCount(0);
        for (Task t : tasks) {
            tableModel.addRow(new Object[]{
                    t.getId(),
                    t.getTitle(),
                    t.getDueDateTime().format(FORMATTER),
                    t.isWeatherSensitive() ? "Yes" : "No",
                    "N/A"
            });
        }
    }

    
    // Add / Edit Tasks
    
    private void openTaskDialog(Task existing) {
        JTextField titleField = new JTextField(existing != null ? existing.getTitle() : "");
        JTextField descField = new JTextField(existing != null ? existing.getDescription() : "");
        JTextField timeField = new JTextField(existing != null ?
                existing.getDueDateTime().format(FORMATTER) :
                LocalDateTime.now().plusDays(1).format(FORMATTER));

        JCheckBox weatherBox = new JCheckBox("Weather Sensitive",
                existing != null && existing.isWeatherSensitive());

        Object[] form = {
                "Title:", titleField,
                "Description:", descField,
                "Due Time (yyyy-MM-dd HH:mm):", timeField,
                weatherBox
        };

        int option = JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Add Task" : "Edit Task",
                JOptionPane.OK_CANCEL_OPTION);

        if (option != JOptionPane.OK_OPTION) return;

        try {
            String id = existing != null ? existing.getId() : UUID.randomUUID().toString();
            LocalDateTime due = LocalDateTime.parse(timeField.getText(), FORMATTER);

            Task task = new Task(id, titleField.getText(), due, weatherBox.isSelected());
            task.setDescription(descField.getText());

            taskService.addTask(task)
                    .subscribeOn(Schedulers.boundedElastic())
                    .subscribe(v -> runOnUi(() -> {
                        loadTasksAsync();
                        statusLabel.setText(" Task saved successfully.");
                    }));

        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Invalid date format.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void editSelectedTask() {
        String id = getSelectedTaskId();
        if (id == null) return;

        taskService.findTaskById(id)
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(task -> runOnUi(() -> openTaskDialog(task)));
    }

    private void deleteSelectedTask() {
        String id = getSelectedTaskId();
        if (id == null) return;

        taskService.removeTask(id)
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(v -> runOnUi(this::loadTasksAsync));
    }

    
    // Weather Update
    
    private void updateWeatherForSelectedTask() {
        String id = getSelectedTaskId();
        if (id == null) return;

        String location = JOptionPane.showInputDialog(this, "Enter city name:", "Jeddah");
        if (location == null || location.isBlank()) return;

        statusLabel.setText(" Fetching weather...");

        taskManager.fetchWeather(location)
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(forecast -> runOnUi(() -> {
                    String status = forecast.getPrecipitationProbability() > 0.5 ?
                            "RISKY (Rain)" : "SAFE";

                    updateTaskStatus(id, status + " (" + forecast.getTemperatureCelsius() + "°C)");
                    statusLabel.setText(" Weather updated.");
                }));
    }

    private void updateTaskStatus(String taskId, String status) {
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            if (tableModel.getValueAt(i, 0).equals(taskId)) {
                tableModel.setValueAt(status, i, 4);
                break;
            }
        }
    }

    
    // Schedule Suggestions
    
    private void suggestSchedule() {
        String location = JOptionPane.showInputDialog(this, "Enter city name:", "Jeddah");
        if (location == null || location.isBlank()) return;

        statusLabel.setText(" Analyzing schedule...");

        taskService.findAllTasksAsList()
                .flatMap(tasks -> schedulePlanner.suggestScheduleForLocation(tasks, location))
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(recs -> runOnUi(() -> showRecommendations(recs)));
    }

    private void showRecommendations(List<ScheduleRecommendation> recs) {
        StringBuilder sb = new StringBuilder("Schedule Recommendations:\n\n");

        if (recs.isEmpty()) {
            sb.append("No weather-sensitive tasks found.");
        } else {
            for (ScheduleRecommendation r : recs) {
                sb.append("- ").append(r.task().getTitle())
                        .append(": ").append(r.recommendation()).append("\n");
            }
        }

        JOptionPane.showMessageDialog(this, sb.toString(),
                "Schedule Suggestions", JOptionPane.INFORMATION_MESSAGE);

        statusLabel.setText(" Schedule ready.");
    }
}
