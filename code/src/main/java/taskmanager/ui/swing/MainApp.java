package taskmanager.ui.swing;

import taskmanager.api.TaskManager;
import taskmanager.model.Task;

import java.time.LocalDateTime;

public class MainApp {

    public static void main(String[] args) {
        // Build the TaskManager using our DefaultTaskManagerBuilder
        TaskManager tm = TaskManager.builder()
                .withWeatherApiKey("NO_KEY_NEEDED_FOR_OPEN_METEO")
                .withStoragePath("tasks.json")
                .build();

        // Add a couple of test tasks only if the list is empty to not spam tasks.json
        if (tm.getTasks().isEmpty()) {
            Task task1 = new Task(
                    "task-001",
                    "Morning run",
                    LocalDateTime.now().plusHours(2),
                    true
            );
            Task task2 = new Task(
                    "task-002",
                    "Coding session",
                    LocalDateTime.now().plusHours(4),
                    false
            );

            tm.addTask(task1);
            tm.addTask(task2);
        }

        System.out.println("Tasks loaded: " + tm.getTasks().size());

        // Wire this to the Swing UI
        SmartTaskManagerFrame frame = new SmartTaskManagerFrame(tm);
        javax.swing.SwingUtilities.invokeLater(() -> frame.setVisible(true));
    }
}