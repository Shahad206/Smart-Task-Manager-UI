package taskmanager.impl;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import taskmanager.model.Task;
import taskmanager.api.TaskService;
import taskmanager.exception.InvalidTaskException;
import taskmanager.exception.TaskNotFoundException;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Default implementation of TaskService.
 * Handles task management using an in-memory concurrent map and persists to a JSON file.
 */
public class DefaultTaskService implements TaskService {

    private final ConcurrentHashMap<String, Task> tasks = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;
    private final File storageFile;

    public DefaultTaskService(String storagePath) {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.storageFile = new File(storagePath != null ? storagePath : "tasks.json");
        loadTasksSync(); // Load initially
    }

    @Override
    public Mono<Void> addTask(Task task) {
        return Mono.fromRunnable(() -> {
            if (task == null || task.getId() == null || task.getTitle() == null || task.getTitle().trim().isEmpty()) {
                throw new InvalidTaskException("Task ID and Title cannot be null or empty.");
            }
            tasks.put(task.getId(), task);
        }).then(saveTasksAsync());
    }

    @Override
    public Mono<Void> removeTask(String taskId) {
        return Mono.fromRunnable(() -> {
            if (taskId == null || !tasks.containsKey(taskId)) {
                throw new TaskNotFoundException("Task with ID " + taskId + " not found.");
            }
            tasks.remove(taskId);
        }).then(saveTasksAsync());
    }

    @Override
    public Mono<Task> findTaskById(String taskId) {
        return Mono.fromCallable(() -> {
            Task task = tasks.get(taskId);
            if (task == null) {
                throw new TaskNotFoundException("Task with ID " + taskId + " not found.");
            }
            return task;
        });
    }

    @Override
    public Flux<Task> findAllTasks() {
        return Flux.fromIterable(tasks.values());
    }

    @Override
    public Mono<List<Task>> findAllTasksAsList() {
        return Mono.just(new ArrayList<>(tasks.values()));
    }

    /**
     * Saves tasks to disk asynchronously on a bounded elastic thread.
     */
    private Mono<Void> saveTasksAsync() {
        return Mono.fromRunnable(() -> {
            try {
                objectMapper.writeValue(storageFile, tasks.values());
            } catch (IOException e) {
                throw new RuntimeException("Failed to save tasks", e);
            }
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    /**
     * Loads tasks from disk synchronously during initialization.
     */
    private void loadTasksSync() {
        if (storageFile.exists()) {
            try {
                List<Task> loadedTasks = objectMapper.readValue(storageFile, new TypeReference<List<Task>>() {});
                for (Task t : loadedTasks) {
                    tasks.put(t.getId(), t);
                }
            } catch (IOException e) {
                System.err.println("Warning: Failed to load tasks from " + storageFile.getName() + " - " + e.getMessage());
            }
        }
    }
}
