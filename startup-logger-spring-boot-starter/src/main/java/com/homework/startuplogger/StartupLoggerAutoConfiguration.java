package com.homework.startuplogger;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.event.EventListener;

import java.net.URI;
import java.time.Instant;

@AutoConfiguration
@ConditionalOnProperty(prefix = "app.startup-logger", name = "enabled", havingValue = "true", matchIfMissing = true)
public class StartupLoggerAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public StartupLogger startupLogger() {
        return new StartupLogger();
    }

    @EventListener
    public StartupInfo startupInfo(ApplicationReadyEvent event) {
        var context = event.getApplicationContext();
        var environment = context.getEnvironment();
        var build = context.getBeanProvider(BuildProperties.class).getIfAvailable();
        String[] profiles = environment.getActiveProfiles();
        String url = environment.getProperty("spring.datasource.url", "");
        return new StartupInfo(
                String.join(", ", profiles.length == 0 ? environment.getDefaultProfiles() : profiles),
                build == null ? "неизвестна" : build.getVersion(),
                databaseAddress(url),
                Instant.ofEpochMilli(context.getStartupDate()),
                event.getTimeTaken().toMillis());
    }

    private String databaseAddress(String url) {
        if (!url.startsWith("jdbc:postgresql://")) {
            return "не указана";
        }
        try {
            URI database = URI.create(url.substring("jdbc:".length()));
            if (database.getHost() == null) {
                return "адрес скрыт";
            }
            int port = database.getPort() == -1 ? 5432 : database.getPort();
            return database.getHost() + ":" + port + database.getRawPath();
        } catch (IllegalArgumentException exception) {
            return "адрес скрыт";
        }
    }
}
