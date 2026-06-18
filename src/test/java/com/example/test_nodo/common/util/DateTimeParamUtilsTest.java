package com.example.test_nodo.common.util;

import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DateTimeParamUtilsTest {
    @Test
    void parseFromConvertsDateOnlyToStartOfDay() {
        LocalDateTime result = DateTimeParamUtils.parseFrom("2026-06-18");

        assertThat(result).isEqualTo(LocalDateTime.of(2026, 6, 18, 0, 0, 0));
    }

    @Test
    void parseToConvertsDateOnlyToEndOfDay() {
        LocalDateTime result = DateTimeParamUtils.parseTo("2026-06-18");

        assertThat(result).isEqualTo(LocalDateTime.of(2026, 6, 18, 23, 59, 59, 999999999));
    }

    @Test
    void parseAcceptsIsoDateTime() {
        LocalDateTime result = DateTimeParamUtils.parseFrom("2026-06-18T09:30:00");

        assertThat(result).isEqualTo(LocalDateTime.of(2026, 6, 18, 9, 30, 0));
    }

    @Test
    void parseAcceptsVietnameseDateOnlyFormat() {
        LocalDateTime result = DateTimeParamUtils.parseFrom("18/06/2026");

        assertThat(result).isEqualTo(LocalDateTime.of(2026, 6, 18, 0, 0, 0));
    }

    @Test
    void parseAcceptsVietnameseDateTimeFormat() {
        LocalDateTime result = DateTimeParamUtils.parseFrom("18/06/2026 09:30:00");

        assertThat(result).isEqualTo(LocalDateTime.of(2026, 6, 18, 9, 30, 0));
    }

    @Test
    void parseThrowsWhenFormatIsInvalid() {
        assertThatThrownBy(() -> DateTimeParamUtils.parseFrom("06-18-2026"))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_DATETIME_FORMAT);
    }
}
