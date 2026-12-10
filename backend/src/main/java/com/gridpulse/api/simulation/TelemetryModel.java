package com.gridpulse.api.simulation;

import com.gridpulse.api.domain.Telemetry;
import java.time.Instant;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Computes the next telemetry reading from the current one.
 * Pure logic: no Spring, no clock, no global randomness, so it is easy to unit-test.
 */
public final class TelemetryModel {

    /** Kinds of trouble the simulator can inject. */
    public enum Fault {
        /** Sudden demand spike, e.g. a heat wave turns on every air conditioner. */
        OVERLOAD,
        /** Cooling failure: the equipment heats up without extra load. */
        OVERHEAT,
        /** Breaker trips or communication is lost: the asset reads 0 kV. */
        OUTAGE
    }

    /** How strongly load is pulled back toward its baseline each tick (0 = never, 1 = instantly). */
    static final double LOAD_REVERSION = 0.1;
    /** Typical random change in load per tick, in percentage points. */
    static final double LOAD_NOISE = 2.0;
    static final double MAX_LOAD_PERCENT = 150;

    /** Outdoor temperature in Redlands; equipment never cools below this. */
    static final double AMBIENT_TEMPERATURE_C = 30;
    /** Each 1% of load heats the equipment by this many degrees at steady state. */
    static final double HEAT_PER_LOAD_PERCENT = 0.45;
    /** How fast temperature catches up with its target (thermal lag). */
    static final double TEMPERATURE_LAG = 0.3;
    static final double TEMPERATURE_NOISE = 0.5;

    /** Voltage wobbles by about 0.5% around nominal. */
    static final double VOLTAGE_NOISE_RATIO = 0.005;

    /** Size of an injected spike: enough to push a normal asset into WARNING or CRITICAL. */
    static final double OVERLOAD_SPIKE_PERCENT = 45;
    static final double OVERHEAT_SPIKE_C = 40;
    /** Chance per tick that a crew restores an offline asset. */
    static final double RESTORE_PROBABILITY = 0.1;

    private final RandomGenerator random;
    private final double faultProbability;

    /**
     * @param random           source of randomness (seeded in tests, so results repeat)
     * @param faultProbability chance per asset per tick of injecting a fault, from 0 to 1
     */
    public TelemetryModel(RandomGenerator random, double faultProbability) {
        if (faultProbability < 0 || faultProbability > 1) {
            throw new IllegalArgumentException("faultProbability must be between 0 and 1: " + faultProbability);
        }
        this.random = Objects.requireNonNull(random, "random");
        this.faultProbability = faultProbability;
    }

    public Telemetry next(Telemetry current, AssetProfile profile, Instant now) {
        if (current.voltageKv() == 0) {
            return random.nextDouble() < RESTORE_PROBABILITY
                    ? restored(current, profile, now)
                    : deEnergized(current, now);
        }
        Telemetry reading = drift(current, profile, now);
        if (random.nextDouble() < faultProbability) {
            Fault fault = Fault.values()[random.nextInt(Fault.values().length)];
            return applyFault(fault, reading);
        }
        return reading;
    }

    /** Applies one fault to a reading. Package-private and deterministic, so each fault can be tested directly. */
    static Telemetry applyFault(Fault fault, Telemetry reading) {
        return switch (fault) {
            case OVERLOAD -> new Telemetry(
                    reading.voltageKv(),
                    Math.min(reading.loadPercent() + OVERLOAD_SPIKE_PERCENT, MAX_LOAD_PERCENT),
                    reading.temperatureC(),
                    reading.recordedAt());
            case OVERHEAT -> new Telemetry(
                    reading.voltageKv(),
                    reading.loadPercent(),
                    reading.temperatureC() + OVERHEAT_SPIKE_C,
                    reading.recordedAt());
            case OUTAGE -> new Telemetry(0, 0, reading.temperatureC(), reading.recordedAt());
        };
    }

    /** Normal operation: small, realistic changes. */
    private Telemetry drift(Telemetry current, AssetProfile profile, Instant now) {
        double load = driftLoad(current.loadPercent(), profile.baselineLoadPercent());
        double temperature = followLoad(current.temperatureC(), load);
        double voltage = profile.nominalVoltageKv() * (1 + VOLTAGE_NOISE_RATIO * random.nextGaussian());
        return new Telemetry(round(voltage, 2), round(load, 1), round(temperature, 1), now);
    }

    /** Mean reversion: move part of the way back to the baseline, plus random noise. */
    private double driftLoad(double load, double baseline) {
        double next = load + LOAD_REVERSION * (baseline - load) + LOAD_NOISE * random.nextGaussian();
        return Math.clamp(next, 0, MAX_LOAD_PERCENT);
    }

    /** Temperature chases a target set by the load, but slowly (equipment has thermal mass). */
    private double followLoad(double temperature, double load) {
        double target = AMBIENT_TEMPERATURE_C + HEAT_PER_LOAD_PERCENT * load;
        double next = temperature + TEMPERATURE_LAG * (target - temperature)
                + TEMPERATURE_NOISE * random.nextGaussian();
        return Math.max(next, AMBIENT_TEMPERATURE_C);
    }

    /**
     * The asset's normal operating point: nominal voltage, baseline load and the matching steady temperature.
     * Used when an operator closes a breaker or resets an asset (US-8).
     */
    public static Telemetry nominal(AssetProfile profile, Instant now) {
        double load = profile.baselineLoadPercent();
        double temperature = AMBIENT_TEMPERATURE_C + HEAT_PER_LOAD_PERCENT * load;
        return new Telemetry(profile.nominalVoltageKv(), load, round(temperature, 1), now);
    }

    /** No power: no voltage, no load, and the equipment cools toward ambient. Also used while a breaker is open. */
    Telemetry deEnergized(Telemetry current, Instant now) {
        double temperature = current.temperatureC()
                + TEMPERATURE_LAG * (AMBIENT_TEMPERATURE_C - current.temperatureC());
        return new Telemetry(0, 0, round(temperature, 1), now);
    }

    /** A crew fixed the problem: power comes back at the nominal level. */
    private Telemetry restored(Telemetry current, AssetProfile profile, Instant now) {
        return new Telemetry(profile.nominalVoltageKv(), profile.baselineLoadPercent(), current.temperatureC(), now);
    }

    private static double round(double value, int decimals) {
        double factor = Math.pow(10, decimals);
        return Math.round(value * factor) / factor;
    }
}