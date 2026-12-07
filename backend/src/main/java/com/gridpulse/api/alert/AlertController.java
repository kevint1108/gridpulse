package com.gridpulse.api.alert;

import com.gridpulse.api.domain.Alert;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Read-only REST API for alerts. */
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
}
