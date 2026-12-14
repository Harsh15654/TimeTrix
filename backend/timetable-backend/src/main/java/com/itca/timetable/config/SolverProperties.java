package com.itca.timetable.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "timetable.solver")
public record SolverProperties(
        @DefaultValue("30") int timeLimitSeconds,
        @DefaultValue("2000000") long nodeLimit) {
}