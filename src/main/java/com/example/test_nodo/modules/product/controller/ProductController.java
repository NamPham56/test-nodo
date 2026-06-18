package com.example.test_nodo.modules.product.controller;

import com.example.test_nodo.common.dto.IdResponse;
import com.example.test_nodo.common.dto.SearchResponse;
import com.example.test_nodo.common.response.ApiResponse;
import com.example.test_nodo.common.service.MessageService;
import com.example.test_nodo.common.util.DateTimeParamUtils;
import com.example.test_nodo.common.util.RequestParamUtils;
import com.example.test_nodo.modules.product.dto.ProductRequest;
import com.example.test_nodo.modules.product.dto.ProductResponse;
import com.example.test_nodo.modules.product.service.ProductService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Locale;

@RestController
@RequestMapping("/api/products")
@Validated
public class ProductController {
    private final ProductService productService;
    private final MessageService messageService;

    public ProductController(ProductService productService, MessageService messageService) {
        this.productService = productService;
        this.messageService = messageService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<IdResponse> create(@Validated(ProductRequest.Create.class) @ModelAttribute ProductRequest request,
                                          Locale locale,
                                          HttpServletRequest servletRequest) {
        RequestParamUtils.rejectDuplicateParams(servletRequest, "name", "product_code", "productCode", "description", "price", "quantity");
        return ApiResponse.success(messageService.get("success", locale), productService.create(request));
    }

    @GetMapping("/search")
    public ResponseEntity<?> search(@RequestParam(required = false) @Size(max = 200, message = "{validation.size_max}") String name,
                                    @RequestParam(name = "product_code", required = false) @Size(max = 50, message = "{validation.size_max}") @Pattern(regexp = "^$|^[a-zA-Z0-9_-]+$", message = "{validation.code_pattern}") String productCode,
                                    @RequestParam(required = false) String createdFrom,
                                    @RequestParam(required = false) String createdTo,
                                    @RequestParam(required = false) @Positive(message = "{validation.positive}") Long categoryId,
                                    @RequestParam(defaultValue = "0") @Min(value = 0, message = "{validation.min}") int page,
                                    @RequestParam(defaultValue = "10") @Min(value = 1, message = "{validation.min}") @Max(value = 100, message = "{validation.max}") int size,
                                    @RequestParam(defaultValue = "false") boolean export,
                                    HttpServletRequest request) {
        RequestParamUtils.rejectDuplicateParams(request, "name", "product_code", "createdFrom", "createdTo", "categoryId", "page", "size", "export");
        LocalDateTime parsedCreatedFrom = DateTimeParamUtils.parseFrom(createdFrom);
        LocalDateTime parsedCreatedTo = DateTimeParamUtils.parseTo(createdTo);
        if (export) {
            byte[] bytes = productService.export(name, productCode, parsedCreatedFrom, parsedCreatedTo, categoryId);
            return excelResponse(bytes, "products.xlsx");
        }
        SearchResponse<ProductResponse> response = productService.search(name, productCode, parsedCreatedFrom, parsedCreatedTo, categoryId, page, size);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ProductResponse getDetail(@PathVariable @Positive(message = "{validation.positive}") Long id) {
        return productService.getDetail(id);
    }

    @PutMapping("/{id}")
    public ApiResponse<ProductResponse> update(@PathVariable @Positive(message = "{validation.positive}") Long id,
                                               @Validated(ProductRequest.Update.class) @ModelAttribute ProductRequest request,
                                               Locale locale,
                                               HttpServletRequest servletRequest) {
        RequestParamUtils.rejectDuplicateParams(servletRequest, "name", "product_code", "productCode", "description", "price", "quantity");
        return ApiResponse.success(messageService.get("success", locale), productService.update(id, request));
    }

    @PutMapping
    public ApiResponse<ProductResponse> updateWithParam(@RequestParam @Positive(message = "{validation.positive}") Long id,
                                                        @Validated(ProductRequest.Update.class) @ModelAttribute ProductRequest request,
                                                        Locale locale,
                                                        HttpServletRequest servletRequest) {
        RequestParamUtils.rejectDuplicateParams(servletRequest, "id", "name", "product_code", "productCode", "description", "price", "quantity");
        return ApiResponse.success(messageService.get("success", locale), productService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable @Positive(message = "{validation.positive}") Long id, Locale locale) {
        productService.softDelete(id);
        return ApiResponse.success(messageService.get("deleted", locale), null);
    }

    private ResponseEntity<byte[]> excelResponse(byte[] bytes, String fileName) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }
}
