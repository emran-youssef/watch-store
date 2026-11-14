package com.eyatrooz.watch_store.common.error.handler;

import com.eyatrooz.watch_store.common.error.ErrorType;
import com.eyatrooz.watch_store.common.error.exception.ApiException;
import com.eyatrooz.watch_store.common.error.exception.TooManyRequestsException;
import com.eyatrooz.watch_store.common.error.response.ErrorResponse;
import lombok.extern.slf4j.Slf4j;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

@Slf4j
@RestControllerAdvice
public class GlobalHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request)
    {
        List<ErrorResponse.FieldErrorItem> fieldErrors = ex.getBindingResult().getFieldErrors()
                .stream()
                .map(fieldError -> new ErrorResponse.FieldErrorItem(fieldError.getField(), fieldError.getDefaultMessage()))
                .toList();

        var response = ErrorResponse
                .build(ErrorType.VALIDATION_FAILED, "Some fields need your attention", fieldErrors, request.getRequestURI());

        return ResponseEntity.status(ErrorType.VALIDATION_FAILED.getStatus()).body(response);
    }

    // Malformed JSON body
    @ExceptionHandler(
            {
                    HttpMessageNotReadableException.class,
                    MissingServletRequestParameterException.class,
                    MissingRequestHeaderException.class,
                    MethodArgumentTypeMismatchException.class
            })
    public ResponseEntity<ErrorResponse> handleBadRequest(Exception ex, HttpServletRequest request){
        var response = ErrorResponse
                .build(ErrorType.VALIDATION_FAILED,
                        "Some of the information sent is invalid. Please check it and try again.",
                                  List.of(), request.getRequestURI());

        return ResponseEntity.status(ErrorType.VALIDATION_FAILED.getStatus()).body(response);
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApiException(ApiException ex, HttpServletRequest request){
        var response = ErrorResponse
                .build(ex.getErrorType(), ex.getMessage(), List.of(), request.getRequestURI());

        return ResponseEntity.status(ex.getErrorType().getStatus()).body(response);
    }

    // Rate limit reached: 429 with Retry-After in seconds
    @ExceptionHandler(TooManyRequestsException.class)
    public ResponseEntity<ErrorResponse> handleTooManyRequests(
            TooManyRequestsException ex,
            HttpServletRequest request)
    {
        var response = ErrorResponse
                .build(ex.getErrorType(), ex.getMessage(), List.of(), request.getRequestURI());

        return ResponseEntity.status(ex.getErrorType().getStatus())
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getWaitSeconds()))
                .body(response);
    }

    // Uploaded file bigger than spring.servlet.multipart.max-file-size (5 MB)
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleFileTooLarge(
            MaxUploadSizeExceededException ex,
            HttpServletRequest request)
    {
        var response = ErrorResponse
                .build(ErrorType.INVALID_FILE, "The image must be 5 MB or smaller", List.of(), request.getRequestURI());

        return ResponseEntity.status(ErrorType.INVALID_FILE.getStatus()).body(response);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(
            NoResourceFoundException ex,
            HttpServletRequest request)
    {
        var response = ErrorResponse
                .build(ErrorType.NOT_FOUND, "The page you are looking for doesn't exist.", List.of(), request.getRequestURI());

        return ResponseEntity.status(ErrorType.NOT_FOUND.getStatus()).body(response);
    }

    // Another request changed the same order first: the @Version check failed
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLock(
            OptimisticLockingFailureException ex,
            HttpServletRequest request)
    {
        var response = ErrorResponse
                .build(ErrorType.INVALID_STATUS_TRANSITION,
                        "This order was just updated. Please refresh and try again.",
                        List.of(), request.getRequestURI());

        return ResponseEntity.status(ErrorType.INVALID_STATUS_TRANSITION.getStatus()).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request){
        log.error("Unexpected error on {} {}", request.getMethod(), request.getRequestURI(), ex);

        var response = ErrorResponse.build(
                ErrorType.INTERNAL_ERROR, "Something went wrong on our side. Please try again later.",
                List.of(), request.getRequestURI());

        return ResponseEntity.status(ErrorType.INTERNAL_ERROR.getStatus()).body(response);
    }

}
