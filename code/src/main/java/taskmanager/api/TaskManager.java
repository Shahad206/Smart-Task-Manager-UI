package taskmanager.api;

import taskmanager.model.*;

import reactor.core.publisher.Mono;
import java.util.List;

/**
 * Main facade for the Smart Task Manager.
 * Other developers will use this to interact with the system.
 */
public interface TaskManager {

    /**
     * Adds a task to the manager.
     * Preconditions: task must not be null, task must have a valid ID.
     * Postconditions: task is stored and will be returned by getTasks().
     * @param task the task to add
     */
    void addTask(Task task);

    /**
     * Removes a task by ID.
     * Preconditions: taskId must not be null and must exist.
     * Postconditions: task is removed from storage.
     * @param taskId the ID of the task to remove
     */
    void removeTask(String taskId);

    /**
     * Retrieves all tasks currently managed.
     * Postconditions: returns a list of tasks.
     * @return a list of Tasks
     */
    List<Task> getTasks();

    /**
     * Fetches weather data asynchronously without blocking.
     * Preconditions: location must not be null or empty.
     * @param location the location string (e.g. "Jeddah")
     * @return a Mono emitting the WeatherForecast
     */
    Mono<WeatherForecast> fetchWeather(String location); 

    /**
     * Retrieves the schedule planner associated with this manager.
     * @return the SchedulePlanner instance
     */
    SchedulePlanner getPlanner();

    // Static factory method to get a new instance of a builder
    static TaskManagerBuilder builder() {
        return new taskmanager.impl.DefaultTaskManagerBuilder(); // Creates and returns the hidden implementation of the builder
    }

    // A nested interface defining the steps to build a TaskManager
    interface TaskManagerBuilder {
        TaskManagerBuilder withWeatherApiKey(String apiKey); // stores the key.
        TaskManagerBuilder withStoragePath(String path);  // optional;stores the file path, if needed
        TaskManager build();//creates the final TaskManager object.
    }
}