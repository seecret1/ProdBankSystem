package com.github.seecret1.cardservice.exception.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.seecret1.cardservice.exception.*;
import com.github.seecret1.common.dto.ErrorResponse;
import feign.FeignException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    private final ObjectMapper objectMapper;

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatchException(
            EntityNotFoundException ex
    ) {
        log.error("GlobalRestControllerAdvice -> EntityNotFoundException: {}", ex.getMessage());
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentTypeMismatchException(
            MethodArgumentTypeMismatchException ex
    ) {
        log.error("GlobalRestControllerAdvice -> MethodArgumentTypeMismatchException: {}", ex.getMessage());
        return buildResponse(HttpStatus.BAD_REQUEST, "Invalid parameter: " + ex.getName());
    }

    @ExceptionHandler(CardExistsException.class)
    public ResponseEntity<ErrorResponse> handleCardExistsException(
            CardExistsException ex
    ) {
        log.error("GlobalRestControllerAdvice -> CardExistsException: {}", ex.getMessage());
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(CardNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleCardNotFoundException(
            CardNotFoundException ex
    ) {
        log.error("GlobalRestControllerAdvice -> CardNotFoundException: {}", ex.getMessage());
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CardActionNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleCardActionNotFoundException(
            CardActionNotFoundException ex
    ) {
        log.warn("Card action was not found: {}", ex.getMessage());
        return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CardActionConflictException.class)
    public ResponseEntity<ErrorResponse> handleCardActionConflictException(
            CardActionConflictException ex
    ) {
        log.warn("Card action conflict: {}", ex.getMessage());
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(InvalidCardActionException.class)
    public ResponseEntity<ErrorResponse> handleInvalidCardActionException(
            InvalidCardActionException ex
    ) {
        log.warn("Invalid card action: {}", ex.getMessage());
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(CardStatusUpdateException.class)
    public ResponseEntity<ErrorResponse> handleCardStatusException(
            CardStatusUpdateException ex
    ) {
        log.error("GlobalRestControllerAdvice -> CardStatusException: {}", ex.getMessage());
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(ExtendedException.class)
    public ResponseEntity<ErrorResponse> handleExtendedException(
            ExtendedException ex
    ) {
        log.error("GlobalRestControllerAdvice -> ExtendedException: {}", ex.getMessage());
        return buildResponse(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(CardDeletedException.class)
    public ResponseEntity<ErrorResponse> handleCardDeletedException(
            CardDeletedException ex
    ) {
        log.error("GlobalRestControllerAdvice -> CardDeletedException: {}", ex.getMessage());
        return buildResponse(HttpStatus.GONE, ex.getMessage());
    }

    @ExceptionHandler(CardExpiryDateException.class)
    public ResponseEntity<ErrorResponse> handleCardExpiryDateException(
            CardExpiryDateException ex
    ) {
        log.error("GlobalRestControllerAdvice -> CardExpiryDateException: {}", ex.getMessage());
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(CardException.class)
    public ResponseEntity<ErrorResponse> handleCardException(
            CardException ex
    ) {
        log.error("GlobalRestControllerAdvice -> CardException: {}", ex.getMessage());
        return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolationException(
            ConstraintViolationException ex
    ) {
        Map<String, String> errors = new HashMap<>();
        ex.getConstraintViolations().forEach(violation -> {
            String fieldName = violation.getPropertyPath().toString();
            String errorMessage = violation.getMessage();
            errors.put(fieldName, errorMessage);
        });

        log.error("GlobalRestControllerAdvice -> ConstraintViolationException: {}", errors);
        return buildResponse(HttpStatus.BAD_REQUEST, errors.toString());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValidException(
            MethodArgumentNotValidException ex
    ) {
        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error -> {
            String fieldName = error.getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        log.error("GlobalRestControllerAdvice -> MethodArgumentNotValidException: {}", errors);
        return buildResponse(HttpStatus.BAD_REQUEST, errors.toString());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadableException(
            HttpMessageNotReadableException ex
    ) {
        log.error("GlobalRestControllerAdvice -> HttpMessageNotReadableException: {}", ex.getMessage());
        return buildResponse(HttpStatus.BAD_REQUEST, "Invalid request body format");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDeniedException(
            AccessDeniedException ex
    ) {
        log.error("GlobalRestControllerAdvice -> AccessDeniedException: {}", ex.getMessage());
        return buildResponse(HttpStatus.FORBIDDEN, "Access denied: " + ex.getMessage());
    }

    @ExceptionHandler(FeignException.Forbidden.class)
    public ResponseEntity<ErrorResponse> handleFeignForbidden(
            FeignException.Forbidden ex
    ) {
        String message = extractUpstreamMessage(ex);
        log.warn("Upstream service denied the operation: {}", message);
        return buildResponse(HttpStatus.FORBIDDEN, message);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleException(
            Exception ex
    ) {
        log.error("Unexpected exception", ex);
        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
    }

    private ResponseEntity<ErrorResponse> buildResponse(
            HttpStatus status,
            String message
    ) {
        return ResponseEntity
                .status(status)
                .body(ErrorResponse
                        .builder()
                        .status(status.value())
                        .message(message)
                        .timestamp(LocalDateTime.now())
                        .build()
                );
    }

    private String extractUpstreamMessage(FeignException ex) {
        try {
            ErrorResponse response = objectMapper.readValue(ex.contentUTF8(), ErrorResponse.class);
            if (response.getMessage() != null && !response.getMessage().isBlank()) {
                return response.getMessage();
            }
        } catch (Exception parseException) {
            log.debug("Could not parse upstream error response", parseException);
        }
        return "Operation is forbidden";
    }
}
