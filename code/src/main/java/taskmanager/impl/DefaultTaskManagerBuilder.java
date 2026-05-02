package taskmanager.impl;

import taskmanager.api.TaskManager;

public class DefaultTaskManagerBuilder implements TaskManager.TaskManagerBuilder {

    private String apiKey;
    private String storagePath;

    @Override
    public TaskManager.TaskManagerBuilder withWeatherApiKey(String apiKey) {
        this.apiKey = apiKey;
        return this;
    }

    @Override
    public TaskManager.TaskManagerBuilder withStoragePath(String path) {
        this.storagePath = path;
        return this;
    }

    @Override
    public TaskManager build() {
        return new DefaultTaskManager(apiKey, storagePath);
    }
}
