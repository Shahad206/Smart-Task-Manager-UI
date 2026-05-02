package taskmanager.api;

import taskmanager.model.*;


import reactor.core.publisher.Mono;

import java.util.List;

public interface SchedulePlanner {

    /**
     * Suggests a schedule or provides warnings based on the weather forecast.
     * Preconditions: tasks and forecast must not be null.
     * @param tasks the list of tasks to analyze
     * @param forecast the weather forecast
     * @return a Mono emitting a list of schedule recommendations
     */
    Mono<List<ScheduleRecommendation>> suggestSchedule(
            List<Task> tasks,
            WeatherForecast forecast);

    /**
     * Fetches weather for the location and suggests a schedule.
     * @param tasks the list of tasks to analyze
     * @param location the location string
     * @return a Mono emitting a list of schedule recommendations
     */
    Mono<List<ScheduleRecommendation>> suggestScheduleForLocation(
            List<Task> tasks,
            String location);
}

