package taskmanager.impl;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import taskmanager.api.SchedulePlanner;
import taskmanager.model.Task;
import taskmanager.model.ScheduleRecommendation;
import taskmanager.model.WeatherForecast;
import taskmanager.service.WeatherService;

import java.util.List;

/**
 * Default implementation of SchedulePlanner.
 * Uses weather forecasts to warn users about scheduling conflicts for weather-sensitive tasks.
 */
public class DefaultSchedulePlanner implements SchedulePlanner {

    private final WeatherService weatherService;

    public DefaultSchedulePlanner(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    @Override
    public Mono<List<ScheduleRecommendation>> suggestSchedule(List<Task> tasks, WeatherForecast forecast) {
        return Flux.fromIterable(tasks)
                .filter(task -> task.isWeatherSensitive() || task.getClass().isAnnotationPresent(taskmanager.api.WeatherSensitive.class))
                .flatMap(task -> {
                    // Simple logic: if task is due soon and it's raining or probability is high
                    if (forecast.getPrecipitationProbability() > 0.5) {
                        return Mono.just(new ScheduleRecommendation(task, "WARNING: High chance of rain. Consider rescheduling."));
                    } else if (forecast.getTemperatureCelsius() > 40.0) {
                        return Mono.just(new ScheduleRecommendation(task, "WARNING: Extreme heat. Avoid outdoor activities."));
                    }
                    return Mono.just(new ScheduleRecommendation(task, "Weather looks fine for this task."));
                })
                .collectList();
    }

    @Override
    public Mono<List<ScheduleRecommendation>> suggestScheduleForLocation(List<Task> tasks, String location) {
        return weatherService.fetchWeather(location)
                .flatMap(forecast -> suggestSchedule(tasks, forecast));
    }
}
