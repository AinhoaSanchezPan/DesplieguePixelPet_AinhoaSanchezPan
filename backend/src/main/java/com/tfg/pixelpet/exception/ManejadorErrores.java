package com.tfg.pixelpet.exception;

import com.tfg.pixelpet.dto.RespuestaError;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<RespuestaError> handleResponseStatus(
        ResponseStatusException exception,
        HttpServletRequest request
    ) {
        int status = exception.getStatusCode().value();
        String message = exception.getReason() == null ? "Error de solicitud." : exception.getReason();

        return ResponseEntity.status(status).body(new RespuestaError(
            Instant.now(),
            status,
            message,
            request.getRequestURI(),
            List.of()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<RespuestaError> handleValidation(
        MethodArgumentNotValidException exception,
        HttpServletRequest request
    ) {
        List<String> errors = exception.getBindingResult().getFieldErrors().stream()
            .map(error -> error.getField() + ": " + error.getDefaultMessage())
            .toList();

        return ResponseEntity.badRequest().body(new RespuestaError(
            Instant.now(),
            HttpStatus.BAD_REQUEST.value(),
            "La solicitud contiene datos inválidos.",
            request.getRequestURI(),
            errors
        ));
    }
}
