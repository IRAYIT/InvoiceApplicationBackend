package com.ikonicit.invoice.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** A business-rule failure with a machine-readable code the frontend can react to. */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}