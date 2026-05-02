package taskmanager.impl;

import reactor.core.publisher.Mono;
import taskmanager.api.SchedulePlanner;
import taskmanager.model.Task;
import taskmanager.api.TaskManager;
import taskmanager.api.TaskService;
import taskmanager.model.WeatherForecast;
import taskmanager.service.WeatherService;

import java.util.List;

/**
 * Default implementation of TaskManager.
 * Acts as the main facade for the API.
 */
public class DefaultTaskManager implements TaskManager {

    private final TaskService taskService;
    private final SchedulePlanner schedulePlanner;
    private final WeatherService weatherService;
    @SuppressWarnings("unused")
    private final String apiKey;

    public DefaultTaskManager(String apiKey, String storagePath) {
        this.apiKey = apiKey; // Open-Meteo doesn't need this, but we store it to fulfill the contract
        this.taskService = new DefaultTaskService(storagePath);
        this.weatherService = new WeatherService();
        this.schedulePlanner = new DefaultSchedulePlanner(this.weatherService);
    }

    @Override
    public void addTask(Task task) {
        // Since TaskManager requires a synchronous addTask, we block or subscribe
        taskService.addTask(task).block();
    }

    @Override
    public void removeTask(String taskId) {
        taskService.removeTask(taskId).block();
    }

    @Override
    public List<Task> getTasks() {
        return taskService.findAllTasksAsList().block();
    }

    @Override
    public Mono<WeatherForecast> fetchWeather(String location) {
        return weatherService.fetchWeather(location);
    }

    @Override
    public SchedulePlanner getPlanner() {
        return schedulePlanner;
    }

    public TaskService getTaskService() {
        return taskService;
    }
}
