package com.gridpulse.api.alert;

import com.gridpulse.api.domain.Alert;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST API for alerts: list the active ones and acknowledge them. */
@RestController
@RequestMapping("/api/v1/alerts")
class AlertController {

    private final AlertEngine alerts;

    AlertController(AlertEngine alerts) {
        this.alerts = alerts;
    }

    /** GET /api/v1/alerts → active (unacknowledged) alerts, most urgent first. */
    @GetMapping
    List<Alert> activeAlerts() {
        return alerts.activeAlerts();
    }

    /** POST /api/v1/alerts/{id}/ack → 200 with the acknowledged alert, or 404 if no active alert has this id. */
    @PostMapping("/{id}/ack")
    Alert acknowledge(@PathVariable String id) {
        return alerts.acknowledge(id).orElseThrow(() -> new AlertNotFoundException(id));
    }
}
