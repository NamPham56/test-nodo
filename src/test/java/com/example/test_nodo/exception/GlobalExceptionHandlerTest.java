package com.example.test_nodo.exception;

import com.example.test_nodo.common.response.ApiResponse;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {
    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        StaticMessageSource messageSource = new StaticMessageSource();
        messageSource.addMessage("error.validation", Locale.forLanguageTag("vi"), "Du lieu khong hop le");
        messageSource.addMessage("error.invalid_request", Locale.forLanguageTag("vi"), "Yeu cau khong hop le");
        messageSource.addMessage("error.invalid_multipart_request", Locale.forLanguageTag("vi"), "Dinh dang multipart/form-data khong hop le");
        messageSource.addMessage("validation.datetime", Locale.forLanguageTag("vi"), "phai dung dinh dang ngay gio yyyy-MM-ddTHH:mm:ss");
        handler = new GlobalExceptionHandler(messageSource);
    }

    @Test
    void typeMismatchReturnsDatetimeMessageForCreatedFrom() {
        MethodArgumentTypeMismatchException exception = new MethodArgumentTypeMismatchException(
                "abc",
                LocalDateTime.class,
                "createdFrom",
                null,
                new IllegalArgumentException("Invalid date")
        );

        ResponseEntity<ApiResponse<Object>> response = handler.handleTypeMismatch(exception, Locale.forLanguageTag("vi"));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage())
                .isEqualTo("Du lieu khong hop le: createdFrom phai dung dinh dang ngay gio yyyy-MM-ddTHH:mm:ss");
    }

    @Test
    void invalidParameterReturnsInvalidRequestWhenItIsNotMultipart() {
        InvalidParameterException exception = new InvalidParameterException("Invalid query parameter");

        ResponseEntity<ApiResponse<Object>> response = handler.handleInvalidParameter(exception, Locale.forLanguageTag("vi"));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Yeu cau khong hop le");
    }

    @Test
    void invalidParameterReturnsMultipartMessageWhenCauseIsMultipart() {
        InvalidParameterException exception = new InvalidParameterException("no multipart boundary was found");

        ResponseEntity<ApiResponse<Object>> response = handler.handleInvalidParameter(exception, Locale.forLanguageTag("vi"));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("Dinh dang multipart/form-data khong hop le");
    }
}
