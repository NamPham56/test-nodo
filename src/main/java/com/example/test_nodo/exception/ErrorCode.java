package com.example.test_nodo.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {

    UNCATEGORIZED_EXCEPTION("error.uncategorized", HttpStatus.INTERNAL_SERVER_ERROR),
    VALIDATION_ERROR("error.validation", HttpStatus.BAD_REQUEST),
    INVALID_REQUEST("error.invalid_request", HttpStatus.BAD_REQUEST),
    API_NOT_FOUND("error.api_not_found", HttpStatus.NOT_FOUND),
    METHOD_NOT_ALLOWED("error.method_not_allowed", HttpStatus.METHOD_NOT_ALLOWED),
    UNSUPPORTED_MEDIA_TYPE("error.unsupported_media_type", HttpStatus.UNSUPPORTED_MEDIA_TYPE),
    MISSING_PARAMETER("error.missing_parameter", HttpStatus.BAD_REQUEST),
    DUPLICATE_PARAMETER("error.duplicate_parameter", HttpStatus.BAD_REQUEST),
    INVALID_MULTIPART_REQUEST("error.invalid_multipart_request", HttpStatus.BAD_REQUEST),
    TYPE_MISMATCH("error.type_mismatch", HttpStatus.BAD_REQUEST),
    INVALID_DATETIME_FORMAT("error.invalid_datetime_format", HttpStatus.BAD_REQUEST),
    INVALID_CREATED_RANGE("error.invalid_created_range", HttpStatus.BAD_REQUEST),
    UPDATE_VALUE_REQUIRED("error.update_value_required", HttpStatus.BAD_REQUEST),

    PRODUCT_NOT_FOUND("product.not_found", HttpStatus.NOT_FOUND),
    PRODUCT_CODE_DUPLICATED("product.code_duplicated", HttpStatus.BAD_REQUEST),
    PRODUCT_CATEGORY_REQUIRED("product.category_required", HttpStatus.BAD_REQUEST),

    CATEGORY_NOT_FOUND("category.not_found", HttpStatus.NOT_FOUND),
    CATEGORY_CODE_DUPLICATED("category.code_duplicated", HttpStatus.BAD_REQUEST),
    CATEGORY_IN_USE_BY_ONLY_CATEGORY_PRODUCTS("category.in_use_by_only_category_products", HttpStatus.BAD_REQUEST),

    IMAGE_NOT_FOUND("image.not_found", HttpStatus.NOT_FOUND),

    FILE_EMPTY("file.empty", HttpStatus.BAD_REQUEST),
    FILE_UPLOAD_ERROR("file.upload_error", HttpStatus.INTERNAL_SERVER_ERROR),
    FILE_TYPE_INVALID("file.type_invalid", HttpStatus.BAD_REQUEST),
    FILE_SIZE_EXCEEDED("file.size_exceeded", HttpStatus.BAD_REQUEST),

    DATA_INTEGRITY_ERROR("db.data_integrity_error", HttpStatus.BAD_REQUEST),
    TRANSACTION_ERROR("db.transaction_error", HttpStatus.INTERNAL_SERVER_ERROR);

    private final String messageKey;
    private final HttpStatus httpStatus;

    ErrorCode(String messageKey, HttpStatus httpStatus) {
        this.messageKey = messageKey;
        this.httpStatus = httpStatus;
    }
}
