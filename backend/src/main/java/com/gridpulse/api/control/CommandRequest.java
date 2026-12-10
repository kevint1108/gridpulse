package com.gridpulse.api.control;

import jakarta.validation.constraints.NotNull;

/** JSON body of POST /api/v1/assets/{id}/commands, e.g. {"type": "OPEN_BREAKER"}. */
public record CommandRequest(@NotNull CommandType type) {
}
