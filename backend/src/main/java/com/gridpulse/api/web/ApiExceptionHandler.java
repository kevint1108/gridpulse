package com.gridpulse.api.web;

import com.gridpulse.api.asset.AssetNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns exceptions from any controller into RFC 9457 problem-detail JSON,
 * so every API error has the same machine-readable shape.
 */
@RestControllerAdvice
class ApiExceptionHandler {

    @ExceptionHandler(AssetNotFoundException.class)
    ProblemDetail handleAssetNotFound(AssetNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Asset not found");
        problem.setProperty("assetId", ex.assetId());
        return problem;
    }
}