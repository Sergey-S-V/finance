package com.homework.startuplogger;

import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Aspect
public class StartupLogger {
    private static final Logger log = LoggerFactory.getLogger(StartupLogger.class);

    @AfterReturning(pointcut = "execution(* com.homework.startuplogger.StartupLoggerAutoConfiguration.startupInfo(..))",
                    returning = "info")
    public void logStartup(StartupInfo info) {
        log.info("Приложение запущено | профиль: {} | версия: {} | БД: {} | старт контекста: {} | запуск: {} мс",
                info.profiles(), info.version(), info.database(), info.startedAt(), info.durationMs());
    }
}
