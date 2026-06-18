package com.example.test_nodo.exception;

import com.example.test_nodo.common.response.ApiResponse;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final MessageSource messageSource;

    public GlobalExceptionHandler(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<Object>> handleAppException(
            AppException exception,
            Locale locale) {

            ErrorCode  errorCode = exception.getErrorCode();
            String message =  getMessage(errorCode.getMessageKey(), locale);
            return ResponseEntity
                    .status(errorCode.getHttpStatus())
                    .body(ApiResponse.error(message, errorCode.getHttpStatus().value()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Object>> handleValidation(MethodArgumentNotValidException exception, Locale locale) {
        String details = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> formatFieldError(error, locale))
                .collect(Collectors.joining("; "));
        String message = getMessage(ErrorCode.VALIDATION_ERROR.getMessageKey(), locale);
        if (!details.isBlank()) {
            message = message + ": " + details;
        }
        return ResponseEntity.badRequest().body(ApiResponse.error(message, 400));
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ApiResponse<Object>> handleBindValidation(BindException exception, Locale locale) {
        String details = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> formatFieldError(error, locale))
                .collect(Collectors.joining("; "));
        String message = getMessage(ErrorCode.VALIDATION_ERROR.getMessageKey(), locale);
        if (!details.isBlank()) {
            message = message + ": " + details;
        }
        return ResponseEntity.badRequest().body(ApiResponse.error(message, 400));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Object>> handleConstraintViolation(ConstraintViolationException exception, Locale locale) {
        String details = exception.getConstraintViolations()
                .stream()
                .map(this::formatConstraintViolation)
                .collect(Collectors.joining("; "));
        String message = getMessage(ErrorCode.VALIDATION_ERROR.getMessageKey(), locale);
        if (!details.isBlank()) {
            message = message + ": " + details;
        }
        return ResponseEntity.badRequest().body(ApiResponse.error(message, 400));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Object>> handleMissingParameter(Locale locale) {
        return build(ErrorCode.MISSING_PARAMETER, locale);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Object>> handleTypeMismatch(MethodArgumentTypeMismatchException exception, Locale locale) {
        String field = exception.getName();
        String messageKey = getTypeMismatchMessageKey(field, exception.getRequiredType());
        String message = getMessage(ErrorCode.VALIDATION_ERROR.getMessageKey(), locale)
                + ": " + field + " " + getMessage(messageKey, locale);
        return ResponseEntity.badRequest().body(ApiResponse.error(message, 400));
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiResponse<Object>> handleNotFound(Locale locale) {
        return build(ErrorCode.API_NOT_FOUND, locale);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleMethodNotAllowed(Locale locale) {
        return build(ErrorCode.METHOD_NOT_ALLOWED, locale);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiResponse<Object>> handleUnsupportedMedia(Locale locale) {
        return build(ErrorCode.UNSUPPORTED_MEDIA_TYPE, locale);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Object>> handleUploadSize(Locale locale) {
        return build(ErrorCode.FILE_SIZE_EXCEEDED, locale);
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ApiResponse<Object>> handleMultipart(Locale locale) {
        return build(ErrorCode.INVALID_MULTIPART_REQUEST, locale);
    }

    @ExceptionHandler(InvalidParameterException.class)
    public ResponseEntity<ApiResponse<Object>> handleInvalidParameter(InvalidParameterException exception, Locale locale) {
        log.warn("Invalid request parameters", exception);
        if (isMultipartException(exception)) {
            return build(ErrorCode.INVALID_MULTIPART_REQUEST, locale);
        }
        return build(ErrorCode.INVALID_REQUEST, locale);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Object>> handleDataIntegrity(Locale locale) {
        return build(ErrorCode.DATA_INTEGRITY_ERROR, locale);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleUncategorized(Exception exception, Locale locale) {
        log.error("Uncategorized exception", exception);
        return build(ErrorCode.UNCATEGORIZED_EXCEPTION, locale);
    }

    private ResponseEntity<ApiResponse<Object>> build(ErrorCode errorCode, Locale locale) {
        return ResponseEntity
                .status(errorCode.getHttpStatus())
                .body(ApiResponse.error(getMessage(errorCode.getMessageKey(), locale), errorCode.getHttpStatus().value()));
    }

    private String formatFieldError(FieldError error, Locale locale) {
        if (hasCode(error, "typeMismatch")) {
            if ("images".equals(error.getField()) || error.getField().startsWith("images[")) {
                return error.getField() + " " + getMessage("validation.image_files", locale);
            }
            return error.getField() + " " + getTypeMismatchMessage(error.getField(), locale);
        }
        return error.getField() + " " + error.getDefaultMessage();
    }

    private String formatConstraintViolation(ConstraintViolation<?> error) {
        String path = error.getPropertyPath().toString();
        int lastDot = path.lastIndexOf('.');
        String field = lastDot >= 0 ? path.substring(lastDot + 1) : path;
        return field + " " + error.getMessage();
    }

    private String getTypeMismatchMessage(String field, Locale locale) {
        return getMessage(getTypeMismatchMessageKey(field, null), locale);
    }

    private String getTypeMismatchMessageKey(String field, Class<?> requiredType) {
        if ("createdFrom".equals(field) || "createdTo".equals(field)) {
            return "validation.datetime";
        }
        if ("price".equals(field)) {
            return "validation.decimal";
        }
        if ("quantity".equals(field) || "id".equals(field) || "page".equals(field) || "size".equals(field)
                || "categoryId".equals(field) || field.startsWith("categoryIds")) {
            return "validation.integer";
        }
        if (isDateTimeType(requiredType)) {
            return "validation.datetime";
        }
        if (requiredType == Float.class || requiredType == Double.class || requiredType == float.class || requiredType == double.class) {
            return "validation.decimal";
        }
        if (isNumberType(requiredType)) {
            return "validation.number";
        }
        return ErrorCode.TYPE_MISMATCH.getMessageKey();
    }

    private boolean hasCode(FieldError error, String code) {
        if (error.getCodes() == null) {
            return false;
        }
        for (String candidate : error.getCodes()) {
            if (candidate != null && candidate.startsWith(code)) {
                return true;
            }
        }
        return false;
    }

    private boolean isNumberType(Class<?> type) {
        return type == byte.class
                || type == short.class
                || type == int.class
                || type == long.class
                || type == float.class
                || type == double.class
                || type == Byte.class
                || type == Short.class
                || type == Integer.class
                || type == Long.class
                || type == Float.class
                || type == Double.class;
    }

    private boolean isDateTimeType(Class<?> type) {
        return type == LocalDateTime.class;
    }

    private String getMessage(String key, Locale locale) {
        return messageSource.getMessage(key, null, key, locale);
    }

    private boolean isMultipartException(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            String className = current.getClass().getName();
            String message = current.getMessage();
            if (className.contains("Multipart")
                    || className.contains("FileUpload")
                    || (message != null && (message.contains("multipart") || message.contains("boundary")))) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
