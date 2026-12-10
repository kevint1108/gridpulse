package com.gridpulse.api.simulation;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Which breakers an operator has opened. While a breaker is open the asset stays de-energized:
 * the simulator neither drifts it nor lets a "crew" restore it.
 */
@Component
public class BreakerRegistry {

    private final Set<String> openBreakers = ConcurrentHashMap.newKeySet();

    /** @return true if the breaker was closed and is now open */
    public boolean open(String assetId) {
        return openBreakers.add(Objects.requireNonNull(assetId, "assetId"));
    }

    /** @return true if the breaker was open and is now closed */
    public boolean close(String assetId) {
        return openBreakers.remove(Objects.requireNonNull(assetId, "assetId"));
    }

    public boolean isOpen(String assetId) {
        return openBreakers.contains(assetId);
    }
}
