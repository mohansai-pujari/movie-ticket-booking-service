package com.movieticket.booking.commonutil.handler;

import com.movieticket.booking.commonutil.constant.ErrorCodes;
import com.movieticket.booking.commonutil.constant.HeaderConstants;
import com.movieticket.booking.commonutil.dto.ErrorResponse;
import com.movieticket.booking.commonutil.exception.BookingException;
import com.movieticket.booking.commonutil.exception.PaymentFailedException;
import com.movieticket.booking.commonutil.exception.SeatUnavailableException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String GENERIC_SERVER_MESSAGE = "An unexpected error occurred";
    private static final String GENERIC_BOOKING_FAILURE_MESSAGE = "Unable to complete booking. Please try again.";

    @ExceptionHandler(BookingException.class)
    public ResponseEntity<ErrorResponse> handleBookingException(BookingException ex, HttpServletRequest request) {
        HttpStatus status = resolveStatus(ex);
        String clientMessage = resolveClientMessage(ex, status);
        if (status.is5xxServerError()) {
            log.error("Booking error path={} code={}: {}", request.getRequestURI(), ex.getErrorCode(), ex.getMessage(), ex);
        } else {
            log.warn("Booking error path={} code={}: {}", request.getRequestURI(), ex.getErrorCode(), ex.getMessage());
        }
        return ResponseEntity.status(status).body(buildError(status, ex.getErrorCode(), clientMessage, request));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        log.warn("Validation failed path={}", request.getRequestURI());
        String message = ex.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(error -> error.getField() + " " + error.getDefaultMessage())
                .orElse("Validation failed");
        Map<String, Object> details = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                details.put(error.getField(), error.getDefaultMessage()));
        return ResponseEntity.badRequest()
                .body(buildError(HttpStatus.BAD_REQUEST, ErrorCodes.VALIDATION_ERROR, message, request, details));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex,
                                                                   HttpServletRequest request) {
        log.warn("Constraint violation path={}", request.getRequestURI());
        String message = ex.getConstraintViolations().stream()
                .findFirst()
                .map(violation -> violation.getPropertyPath() + " " + violation.getMessage())
                .orElse("Validation failed");
        return ResponseEntity.badRequest()
                .body(buildError(HttpStatus.BAD_REQUEST, ErrorCodes.VALIDATION_ERROR, message, request));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParam(MissingServletRequestParameterException ex,
                                                            HttpServletRequest request) {
        log.warn("Missing request parameter path={} param={}", request.getRequestURI(), ex.getParameterName());
        String message = ex.getParameterName() + " query parameter is required";
        return ResponseEntity.badRequest()
                .body(buildError(HttpStatus.BAD_REQUEST, ErrorCodes.VALIDATION_ERROR, message, request));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                            HttpServletRequest request) {
        log.warn("Invalid request parameter path={} param={}", request.getRequestURI(), ex.getName());
        String expectedType = ex.getRequiredType() != null ? ex.getRequiredType().getSimpleName() : "valid type";
        String message = "Invalid value for parameter '" + ex.getName() + "': expected " + expectedType;
        return ResponseEntity.badRequest()
                .body(buildError(HttpStatus.BAD_REQUEST, ErrorCodes.VALIDATION_ERROR, message, request));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(IllegalArgumentException ex, HttpServletRequest request) {
        log.warn("Invalid argument path={}: {}", request.getRequestURI(), ex.getMessage());
        String message = ex.getMessage() != null && !ex.getMessage().isBlank()
                ? ex.getMessage()
                : "Invalid request parameter";
        return ResponseEntity.badRequest()
                .body(buildError(HttpStatus.BAD_REQUEST, ErrorCodes.VALIDATION_ERROR, message, request));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        log.warn("Malformed request body path={}", request.getRequestURI());
        return ResponseEntity.badRequest()
                .body(buildError(HttpStatus.BAD_REQUEST, ErrorCodes.VALIDATION_ERROR,
                        "Malformed request body or invalid enum value", request));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
                                                                  HttpServletRequest request) {
        log.warn("Method not allowed path={} method={}", request.getRequestURI(), ex.getMethod());
        String message = "HTTP method " + ex.getMethod() + " is not supported for this endpoint";
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(buildError(HttpStatus.METHOD_NOT_ALLOWED, ErrorCodes.METHOD_NOT_ALLOWED, message, request));
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleUnsupportedMediaType(HttpMediaTypeNotSupportedException ex,
                                                                      HttpServletRequest request) {
        log.warn("Unsupported media type path={} contentType={}", request.getRequestURI(), ex.getContentType());
        String message = "Unsupported Content-Type. Use application/json for request bodies.";
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
                .body(buildError(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorCodes.UNSUPPORTED_MEDIA_TYPE, message, request));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(NoResourceFoundException ex, HttpServletRequest request) {
        log.warn("Resource not found path={}", request.getRequestURI());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(buildError(HttpStatus.NOT_FOUND, ErrorCodes.RESOURCE_NOT_FOUND,
                        "Endpoint not found: " + request.getRequestURI(), request));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Data integrity violation path={}", request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(buildError(HttpStatus.CONFLICT, ErrorCodes.DUPLICATE_REQUEST,
                        "Duplicate request or resource conflict", request));
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLock(ObjectOptimisticLockingFailureException ex,
                                                              HttpServletRequest request) {
        log.warn("Optimistic locking failure path={}", request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(buildError(HttpStatus.CONFLICT, ErrorCodes.SEAT_UNAVAILABLE,
                        "Resource was updated by another request. Please retry.", request));
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ErrorResponse> handleDataAccess(DataAccessException ex, HttpServletRequest request) {
        log.error("Database error path={}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return ResponseEntity.internalServerError()
                .body(buildError(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCodes.INTERNAL_ERROR, GENERIC_SERVER_MESSAGE, request));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error path={}: {}", request.getRequestURI(), ex.getMessage(), ex);
        return ResponseEntity.internalServerError()
                .body(buildError(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCodes.INTERNAL_ERROR, GENERIC_SERVER_MESSAGE, request));
    }

    private HttpStatus resolveStatus(BookingException ex) {
        if (ex instanceof PaymentFailedException) {
            return HttpStatus.PAYMENT_REQUIRED;
        }
        if (ex instanceof SeatUnavailableException) {
            return HttpStatus.CONFLICT;
        }
        return switch (ex.getErrorCode()) {
            case ErrorCodes.VALIDATION_ERROR, ErrorCodes.INVALID_SEAT_FOR_SHOW, ErrorCodes.INVALID_PAYMENT_GATEWAY,
                    ErrorCodes.INVALID_DISCOUNT_CODE, ErrorCodes.BOOKING_NOT_CANCELLABLE,
                    ErrorCodes.INVOICE_NOT_AVAILABLE ->
                    HttpStatus.BAD_REQUEST;
            case ErrorCodes.UNAUTHORIZED_BOOKING_ACCESS -> HttpStatus.FORBIDDEN;
            case ErrorCodes.RESOURCE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case ErrorCodes.SHOW_ALREADY_STARTED, ErrorCodes.CANCELLATION_NOT_ENABLED,
                    ErrorCodes.CANCELLATION_WINDOW_CLOSED ->
                    HttpStatus.UNPROCESSABLE_ENTITY;
            case ErrorCodes.PAYMENT_GATEWAY_ERROR -> HttpStatus.BAD_GATEWAY;
            case ErrorCodes.SCREEN_SCHEDULE_CONFLICT, ErrorCodes.DUPLICATE_REQUEST -> HttpStatus.CONFLICT;
            case ErrorCodes.BOOKING_WORKFLOW_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }

    private String resolveClientMessage(BookingException ex, HttpStatus status) {
        if (!status.is5xxServerError()) {
            return ex.getMessage();
        }
        if (ErrorCodes.BOOKING_WORKFLOW_ERROR.equals(ex.getErrorCode())) {
            return GENERIC_BOOKING_FAILURE_MESSAGE;
        }
        if (ErrorCodes.PAYMENT_GATEWAY_ERROR.equals(ex.getErrorCode())) {
            return ex.getMessage();
        }
        return GENERIC_SERVER_MESSAGE;
    }

    private ErrorResponse buildError(HttpStatus status, String error, String message, HttpServletRequest request) {
        return buildError(status, error, message, request, null);
    }

    private ErrorResponse buildError(HttpStatus status, String error, String message, HttpServletRequest request,
                                     Map<String, Object> details) {
        ErrorResponse response = new ErrorResponse();
        response.setTimestamp(Instant.now());
        response.setStatus(status.value());
        response.setError(error);
        response.setMessage(message);
        response.setPath(request.getRequestURI());
        response.setCorrelationId(resolveCorrelationId(request));
        if (details != null && !details.isEmpty()) {
            response.setDetails(details);
        }
        return response;
    }

    private String resolveCorrelationId(HttpServletRequest request) {
        String fromHeader = request.getHeader(HeaderConstants.CORRELATION_ID);
        if (fromHeader != null && !fromHeader.isBlank()) {
            return fromHeader;
        }
        String fromMdc = MDC.get(HeaderConstants.CORRELATION_ID);
        return fromMdc != null ? fromMdc : UUID.randomUUID().toString();
    }
}
