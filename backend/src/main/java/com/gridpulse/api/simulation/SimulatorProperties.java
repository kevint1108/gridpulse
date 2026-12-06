package com.gridpulse.api.simulation;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Typed settings for the telemetry simulator, bound from "gridpulse.simulator.*" properties.
 *
 * @param enabled          turn the scheduled job on or off (off in API tests)
 * @param intervalMs       time between ticks, in milliseconds
 * @param faultProbability chance per asset per tick of injecting a fault, from 0 to 1
 * @param seed             optional random seed; set it to replay exactly the same simulation
 */
@Validated
@ConfigurationProperties(prefix = "gridpulse.simulator")
public record SimulatorProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("3000") @Positive long intervalMs,
        @DefaultValue("0.02") @DecimalMin("0.0") @DecimalMax("1.0") double faultProbability,
        Long seed) {
}