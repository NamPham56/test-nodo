package com.example.test_nodo.common.util;

import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

public final class DateTimeParamUtils {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;
    private static final DateTimeFormatter VI_DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter VI_DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private DateTimeParamUtils() {
    }

    public static LocalDateTime parseFrom(String value) {
        return parse(value, false);
    }

    public static LocalDateTime parseTo(String value) {
        return parse(value, true);
    }

    private static LocalDateTime parse(String value, boolean endOfDay) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        try {
            if (trimmed.contains("T")) {
                return LocalDateTime.parse(trimmed, DATE_TIME_FORMATTER);
            }
            if (trimmed.contains("/")) {
                if (trimmed.contains(" ")) {
                    return LocalDateTime.parse(trimmed, VI_DATE_TIME_FORMATTER);
                }
                LocalDate date = LocalDate.parse(trimmed, VI_DATE_FORMATTER);
                return endOfDay ? date.atTime(LocalTime.MAX) : date.atStartOfDay();
            }
            LocalDate date = LocalDate.parse(trimmed, DATE_FORMATTER);
            return endOfDay ? date.atTime(LocalTime.MAX) : date.atStartOfDay();
        } catch (DateTimeParseException exception) {
            throw new AppException(ErrorCode.INVALID_DATETIME_FORMAT);
        }
    }
}
