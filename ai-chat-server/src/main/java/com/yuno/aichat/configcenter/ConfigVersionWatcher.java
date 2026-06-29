package com.yuno.aichat.configcenter;

import com.yuno.aichat.repository.BotConfigRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ConfigVersionWatcher {
    private final BotConfigRepository repository;
    private final BotConfigCenter configCenter;

    public ConfigVersionWatcher(BotConfigRepository repository, BotConfigCenter configCenter) {
        this.repository = repository;
        this.configCenter = configCenter;
    }

    @Scheduled(fixedDelay = 2000)
    public void watch() {
        long dbVersion = repository.currentVersion();
        if (dbVersion > 0 && dbVersion != configCenter.getSnapshot().getVersionNo()) {
            configCenter.reload("version_changed");
        }
    }
}
