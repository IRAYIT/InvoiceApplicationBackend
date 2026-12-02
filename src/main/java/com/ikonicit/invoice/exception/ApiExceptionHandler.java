package com.ikonicit.invoice.exception;

import com.ikonicit.invoice.controller.AccountController;
import com.ikonicit.invoice.controller.AuthController;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Scoped to the auth controllers only, so the error format of your existing
 * endpoints does not change.
 */
@RestControllerAdvice(assignableTypes = {AuthController.class, AccountController.class})
public class ApiExceptionHandler {

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, Object>> onApi(ApiException e) {
        Map<String, Object> body = Map.of("code", e.getCode(), "message", e.getMessage());
        return ResponseEntity.status(e.getStatus()).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> onValidation(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .findFirst()
                .orElse("Invalid request");
        Map<String, Object> body = Map.of("code", "VALIDATION_ERROR", "message", msg);
        return ResponseEntity.badRequest().body(body);
    }
}