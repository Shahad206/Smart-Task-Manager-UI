package taskmanager.api;

import taskmanager.model.*;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Service for task operations.
 */
public interface TaskService {

    /**
     * Adds a task asynchronously.
     * Preconditions: task must not be null and must have a valid ID.
     * @param task the task to add
     * @return a Mono that completes when the task is added
     */
    Mono<Void> addTask(Task task);

    /**
     * Removes a task asynchronously.
     * Preconditions: taskId must not be null.
     * @param taskId the ID of the task to remove
     * @return a Mono that completes when the task is removed
     */
    Mono<Void> removeTask(String taskId);

    /**
     * Finds a task by ID asynchronously.
     * @param taskId the ID of the task to find
     * @return a Mono emitting the Task, or completing with an error if not found
     */
    Mono<Task> findTaskById(String taskId);

    /**
     * Retrieves all tasks as a reactive stream.
     * @return a Flux emitting all tasks
     */
    Flux<Task> findAllTasks();

    /**
     * Retrieves all tasks as a single list asynchronously.
     * @return a Mono emitting the list of all tasks
     */
    Mono<List<Task>> findAllTasksAsList();
}