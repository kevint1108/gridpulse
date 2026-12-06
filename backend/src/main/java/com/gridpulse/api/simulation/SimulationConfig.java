package com.gridpulse.api.simulation;

import java.time.Clock;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Wires the pure simulation classes into Spring and turns on scheduled jobs. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableConfigurationProperties(SimulatorProperties.class)
class SimulationConfig {

    @Bean
    TelemetryModel telemetryModel(SimulatorProperties properties) {
        RandomGenerator random = properties.seed() == null
                ? new SplittableRandom()
                : new SplittableRandom(properties.seed());
        return new TelemetryModel(random, properties.faultProbability());
    }

    /** The current time, as a bean so tests can replace it with a fixed clock. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}