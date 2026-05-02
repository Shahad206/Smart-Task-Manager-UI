package taskmanager.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import reactor.core.publisher.Mono;
import taskmanager.exception.WeatherAPIException;
import taskmanager.model.WeatherForecast;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class WeatherService {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<String, CachedWeather> cache = new ConcurrentHashMap<>();
    private static final long CACHE_DURATION_MS = TimeUnit.MINUTES.toMillis(10);

    public WeatherService() {
        this.httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_2).build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Fetches weather data for a given location using Open-Meteo API.
     * Uses an in-memory cache to avoid spamming the API.
     *
     * @param location The city name (e.g., "Jeddah")
     * @return A Mono emitting the WeatherForecast
     */
    public Mono<WeatherForecast> fetchWeather(String location) {
        return Mono.defer(() -> {
            CachedWeather cached = cache.get(location.toLowerCase());
            if (cached != null && (System.currentTimeMillis() - cached.timestamp < CACHE_DURATION_MS)) {
                return Mono.just(cached.forecast);
            }
            return fetchGeocoding(location)
                    .flatMap(this::fetchWeatherFromCoords)
                    .doOnNext(forecast -> cache.put(location.toLowerCase(), new CachedWeather(forecast, System.currentTimeMillis())))
                    .onErrorMap(e -> new WeatherAPIException("Failed to fetch weather for " + location + ": " + e.getMessage()));
        });
    }

    private Mono<Coordinates> fetchGeocoding(String location) {
        String url = "https://geocoding-api.open-meteo.com/v1/search?name=" + location.replace(" ", "+") + "&count=1&language=en&format=json";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        return Mono.fromFuture(httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString()))
                .flatMap(response -> {
                    try {
                        JsonNode root = objectMapper.readTree(response.body());
                        if (root.has("results") && root.get("results").isArray() && root.get("results").size() > 0) {
                            JsonNode result = root.get("results").get(0);
                            double lat = result.get("latitude").asDouble();
                            double lon = result.get("longitude").asDouble();
                            String name = result.get("name").asText();
                            return Mono.just(new Coordinates(lat, lon, name));
                        } else {
                            return Mono.error(new WeatherAPIException("Location not found: " + location));
                        }
                    } catch (Exception e) {
                        return Mono.error(e);
                    }
                });
    }

    private Mono<WeatherForecast> fetchWeatherFromCoords(Coordinates coords) {
        String url = String.format("https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,precipitation,weather_code",
                coords.lat(), coords.lon());
        
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        return Mono.fromFuture(httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString()))
                .flatMap(response -> {
                    try {
                        JsonNode root = objectMapper.readTree(response.body());
                        if (root.has("current")) {
                            JsonNode current = root.get("current");
                            double temp = current.get("temperature_2m").asDouble();
                            double precip = current.get("precipitation").asDouble();
                            int weatherCode = current.get("weather_code").asInt();
                            
                            String condition = mapWeatherCode(weatherCode);
                            // Normalize precipitation to a probability-like scale (0.0 to 1.0) for simplicity
                            // E.g., if precipitation > 0, we can say it's highly probable it's raining right now
                            double precipProb = precip > 0 ? 1.0 : 0.0;
                            
                            WeatherForecast forecast = new WeatherForecast(
                                    coords.name(),
                                    LocalDateTime.now(),
                                    temp,
                                    condition,
                                    precipProb
                            );
                            return Mono.just(forecast);
                        } else {
                            return Mono.error(new WeatherAPIException("Invalid weather response"));
                        }
                    } catch (Exception e) {
                        return Mono.error(e);
                    }
                });
    }

    private String mapWeatherCode(int code) {
        if (code == 0) return "Clear";
        if (code <= 3) return "Cloudy";
        if (code <= 48) return "Fog";
        if (code <= 67) return "Rain";
        if (code <= 77) return "Snow";
        if (code <= 82) return "Showers";
        if (code <= 99) return "Thunderstorm";
        return "Unknown";
    }

    private record Coordinates(double lat, double lon, String name) {}

    private record CachedWeather(WeatherForecast forecast, long timestamp) {}
}
