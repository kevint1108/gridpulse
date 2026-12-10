package com.gridpulse.api.control;

import com.gridpulse.api.domain.Asset;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Write API: operators send commands to assets. */
@RestController
class CommandController {

    private final GridCommandService commands;

    CommandController(GridCommandService commands) {
        this.commands = commands;
    }

    /**
     * POST /api/v1/assets/{id}/commands with {"type": "OPEN_BREAKER" | "CLOSE_BREAKER" | "RESET"}
     * → 200 with the updated asset, 400 if the body is invalid, 404 if the asset does not exist.
     */
    @PostMapping("/api/v1/assets/{id}/commands")
    Asset execute(@PathVariable String id, @Valid @RequestBody CommandRequest request) {
        return commands.execute(id, request.type());
    }
}
