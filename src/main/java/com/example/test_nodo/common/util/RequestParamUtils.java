package com.example.test_nodo.common.util;

import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;

public final class RequestParamUtils {
    private RequestParamUtils() {
    }

    public static void rejectDuplicateParams(HttpServletRequest request, String... paramNames) {
        if (request == null || paramNames == null) {
            return;
        }
        for (String paramName : paramNames) {
            String[] values = request.getParameterValues(paramName);
            if (values != null && values.length > 1) {
                throw new AppException(ErrorCode.DUPLICATE_PARAMETER);
            }
        }
    }
}
