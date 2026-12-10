package com.gridpulse.api.web;

import com.gridpulse.api.alert.AlertNotFoundException;
import com.gridpulse.api.asset.AssetNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns exceptions from any controller into RFC 9457 problem-detail JSON,
 * so every API error has the same machine-readable shape.
 * Extending ResponseEntityExceptionHandler gives the same format to Spring's own errors,
 * e.g. 400 for unreadable JSON, unknown enum values or failed @Valid checks.
 */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(AssetNotFoundException.class)
    ProblemDetail handleAssetNotFound(AssetNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Asset not found");
        problem.setProperty("assetId", ex.assetId());
        return problem;
    }

    @ExceptionHandler(AlertNotFoundException.class)
    ProblemDetail handleAlertNotFound(AlertNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Alert not found");
        problem.setProperty("alertId", ex.alertId());
        return problem;
    }
}
