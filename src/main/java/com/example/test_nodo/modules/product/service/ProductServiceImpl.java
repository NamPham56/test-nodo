package com.example.test_nodo.modules.product.service;

import com.example.test_nodo.common.dto.IdResponse;
import com.example.test_nodo.common.dto.ImageResponse;
import com.example.test_nodo.common.dto.PageResponse;
import com.example.test_nodo.common.dto.SearchResponse;
import com.example.test_nodo.common.service.FileStorageService;
import com.example.test_nodo.common.util.ExcelExportUtils;
import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;
import com.example.test_nodo.modules.category.entity.Category;
import com.example.test_nodo.modules.category.repository.CategoryRepository;
import com.example.test_nodo.modules.product.dto.ProductRequest;
import com.example.test_nodo.modules.product.dto.ProductResponse;
import com.example.test_nodo.modules.product.entity.Product;
import com.example.test_nodo.modules.product.entity.ProductCategory;
import com.example.test_nodo.modules.product.entity.ProductImage;
import com.example.test_nodo.modules.product.mapper.ProductMapper;
import com.example.test_nodo.modules.product.repository.ProductCategoryRepository;
import com.example.test_nodo.modules.product.repository.ProductImageRepository;
import com.example.test_nodo.modules.product.repository.ProductRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProductServiceImpl implements ProductService {
    private static final String ACTIVE = "1";
    private static final String DELETED = "0";
    private static final char LIKE_ESCAPE = '\\';
    private static final List<String> EXPORT_HEADERS = List.of("ID", "Tên", "Mã", "Giá", "Số lượng", "Ngày tạo", "Ngày sửa", "Danh mục");

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductCategoryRepository productCategoryRepository;
    private final ProductImageRepository productImageRepository;
    private final FileStorageService fileStorageService;
    private final ProductMapper productMapper;

    public ProductServiceImpl(ProductRepository productRepository,
                              CategoryRepository categoryRepository,
                              ProductCategoryRepository productCategoryRepository,
                              ProductImageRepository productImageRepository,
                              FileStorageService fileStorageService,
                              ProductMapper productMapper) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.productCategoryRepository = productCategoryRepository;
        this.productImageRepository = productImageRepository;
        this.fileStorageService = fileStorageService;
        this.productMapper = productMapper;
    }

    @Transactional
    @Override
    public IdResponse create(ProductRequest request) {
        if (productRepository.existsByProductCodeAndStatus(request.getProductCode(), ACTIVE)) {
            throw new AppException(ErrorCode.PRODUCT_CODE_DUPLICATED);
        }
        validateCategoryIdsRequired(request.getCategoryIds());
        Map<Long, Category> activeCategories = loadActiveCategories(request.getCategoryIds());

        Product product = productMapper.toEntity(request);
        Product saved = productRepository.save(product);
        syncCategories(saved, request.getCategoryIds(), activeCategories);
        saveImages(saved, request.getImages());
        return new IdResponse(saved.getId());
    }

    @Transactional(readOnly = true)
    @Override
    public SearchResponse<ProductResponse> search(String name, String productCode, LocalDateTime createdFrom,
                                                  LocalDateTime createdTo, Long categoryId, int page, int size) {
        validateCreatedRange(createdFrom, createdTo);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdDate"));
        Page<Product> result = productRepository.findAll(buildSpec(name, productCode, createdFrom, createdTo, categoryId), pageable);
        Map<Long, String> categoryMap = loadCategoryNames(result.getContent());
        Map<Long, List<ImageResponse>> imageMap = loadImages(result.getContent());
        List<ProductResponse> data = result.getContent().stream()
                .map(product -> productMapper.toResponse(product, categoryMap.getOrDefault(product.getId(), ""), imageMap.getOrDefault(product.getId(), List.of())))
                .toList();
        return new SearchResponse<>(data, new PageResponse(result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.hasNext(), result.hasPrevious()));
    }

    @Transactional(readOnly = true)
    @Override
    public ProductResponse getDetail(Long id) {
        Product product = productRepository.findByIdAndStatus(id, ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_FOUND));
        return productMapper.toResponse(product,
                loadCategoryNames(List.of(product)).getOrDefault(id, ""),
                loadImages(List.of(product)).getOrDefault(id, List.of()));
    }

    @Transactional
    @Override
    public ProductResponse update(Long id, ProductRequest request) {
        boolean hasNewImages = fileStorageService.hasNewFiles(request.getImages());
        if (!hasUpdateValue(request, hasNewImages)) {
            throw new AppException(ErrorCode.UPDATE_VALUE_REQUIRED);
        }

        Product product = productRepository.findByIdAndStatus(id, ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_FOUND));
        if (request.getProductCode() != null
                && productRepository.existsByProductCodeAndIdNotAndStatus(request.getProductCode(), id, ACTIVE)) {
            throw new AppException(ErrorCode.PRODUCT_CODE_DUPLICATED);
        }
        Map<Long, Category> activeCategories = request.getCategoryIds() == null ? Map.of() : loadActiveCategories(request.getCategoryIds());

        applyUpdateRequest(product, request);
        Product saved = productRepository.save(product);
        if (request.getCategoryIds() != null) {
            syncCategories(saved, request.getCategoryIds(), activeCategories);
        }
        if (hasNewImages) {
            softDeleteImages(id);
            saveImages(saved, request.getImages());
        }
        return productMapper.toResponse(saved, loadCategoryNames(List.of(saved)).getOrDefault(id, ""), loadImages(List.of(saved)).getOrDefault(id, List.of()));
    }

    @Transactional
    @Override
    public void softDelete(Long id) {
        Product product = productRepository.findByIdAndStatus(id, ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.PRODUCT_NOT_FOUND));
        LocalDateTime now = LocalDateTime.now();
        productCategoryRepository.softDeleteActiveByProductId(id, ACTIVE, DELETED, now);
        productImageRepository.softDeleteActiveByProductId(id, ACTIVE, DELETED, now);
        product.setStatus(DELETED);
        product.setModifiedDate(now);
        productRepository.save(product);
    }

    @Transactional(readOnly = true)
    @Override
    public byte[] export(String name, String productCode, LocalDateTime createdFrom, LocalDateTime createdTo, Long categoryId) {
        validateCreatedRange(createdFrom, createdTo);
        List<Product> products = productRepository.findAll(
                buildSpec(name, productCode, createdFrom, createdTo, categoryId),
                Sort.by(Sort.Direction.DESC, "createdDate")
        );
        Map<Long, String> categoryMap = loadCategoryNames(products);
        List<List<Object>> rows = products.stream()
                .map(product -> Arrays.<Object>asList(
                        product.getId(),
                        product.getName(),
                        product.getProductCode(),
                        product.getPrice(),
                        product.getQuantity(),
                        product.getCreatedDate(),
                        product.getModifiedDate(),
                        categoryMap.getOrDefault(product.getId(), "")
                ))
                .toList();
        return ExcelExportUtils.export("Products", EXPORT_HEADERS, rows);
    }

    private Specification<Product> buildSpec(String name, String productCode, LocalDateTime createdFrom,
                                             LocalDateTime createdTo, Long categoryId) {
        return (root, query, builder) -> {
            String normalizedName = normalizeSearchText(name);
            String normalizedProductCode = normalizeSearchText(productCode);
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("status"), ACTIVE));
            if (normalizedName != null) {
                predicates.add(builder.like(builder.lower(root.get("name")), containsLikePattern(normalizedName), LIKE_ESCAPE));
            }
            if (normalizedProductCode != null) {
                predicates.add(builder.like(builder.lower(root.get("productCode")), containsLikePattern(normalizedProductCode), LIKE_ESCAPE));
            }
            if (createdFrom != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("createdDate"), createdFrom));
            }
            if (createdTo != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("createdDate"), createdTo));
            }
            if (categoryId != null) {
                Join<Product, ProductCategory> productCategory = root.join("productCategories", JoinType.INNER);
                predicates.add(builder.equal(productCategory.get("category").get("id"), categoryId));
                predicates.add(builder.equal(productCategory.get("status"), ACTIVE));
                predicates.add(builder.equal(productCategory.get("category").get("status"), ACTIVE));
                query.distinct(true);
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private String normalizeSearchText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String containsLikePattern(String value) {
        return "%" + escapeLike(value.toLowerCase()) + "%";
    }

    private String escapeLike(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    private void validateCreatedRange(LocalDateTime createdFrom, LocalDateTime createdTo) {
        if (createdFrom != null && createdTo != null && createdFrom.isAfter(createdTo)) {
            throw new AppException(ErrorCode.INVALID_CREATED_RANGE);
        }
    }

    private void validateCategoryIdsRequired(List<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            throw new AppException(ErrorCode.PRODUCT_CATEGORY_REQUIRED);
        }
    }

    private boolean hasUpdateValue(ProductRequest request, boolean hasNewImages) {
        return request.getName() != null
                || request.getProductCode() != null
                || request.getDescription() != null
                || request.getPrice() != null
                || request.getQuantity() != null
                || request.getCategoryIds() != null
                || hasNewImages;
    }

    private void applyUpdateRequest(Product product, ProductRequest request) {
        if (request.getName() != null) {
            product.setName(request.getName());
        }
        if (request.getProductCode() != null) {
            product.setProductCode(request.getProductCode());
        }
        if (request.getDescription() != null) {
            product.setDescription(request.getDescription());
        }
        if (request.getPrice() != null) {
            product.setPrice(request.getPrice());
        }
        if (request.getQuantity() != null) {
            product.setQuantity(request.getQuantity());
        }
        product.setStatus(ACTIVE);
    }

    private Map<Long, Category> loadActiveCategories(List<Long> categoryIds) {
        validateCategoryIdsRequired(categoryIds);
        Set<Long> requestedIds = new HashSet<>(categoryIds);

        List<Category> categories = categoryRepository.findAllById(requestedIds);
        Map<Long, Category> activeCategories = categories.stream()
                .filter(category -> ACTIVE.equals(category.getStatus()))
                .collect(Collectors.toMap(Category::getId, category -> category));
        if (activeCategories.size() != requestedIds.size()) {
            throw new AppException(ErrorCode.CATEGORY_NOT_FOUND);
        }
        return activeCategories;
    }

    private void syncCategories(Product product, List<Long> categoryIds, Map<Long, Category> activeCategories) {
        Set<Long> requestedIds = new HashSet<>(categoryIds);

        Map<Long, ProductCategory> existing = new HashMap<>();
        productCategoryRepository.findByProductId(product.getId()).forEach(productCategory -> {
            Long categoryId = productCategory.getCategory().getId();
            ProductCategory current = existing.get(categoryId);
            if (current == null || ACTIVE.equals(productCategory.getStatus())) {
                existing.put(categoryId, productCategory);
            }
        });

        existing.forEach((categoryId, productCategory) -> {
            if (!requestedIds.contains(categoryId) && ACTIVE.equals(productCategory.getStatus())) {
                productCategory.setStatus(DELETED);
                productCategory.setModifiedDate(LocalDateTime.now());
                productCategoryRepository.save(productCategory);
            }
        });

        requestedIds.forEach(categoryId -> {
            ProductCategory productCategory = existing.get(categoryId);
            if (productCategory == null) {
                productCategory = new ProductCategory();
                productCategory.setProduct(product);
                productCategory.setCategory(activeCategories.get(categoryId));
            }
            productCategory.setStatus(ACTIVE);
            productCategory.setModifiedDate(LocalDateTime.now());
            productCategoryRepository.save(productCategory);
        });
    }

    private void saveImages(Product product, List<MultipartFile> images) {
        if (!fileStorageService.hasNewFiles(images)) {
            return;
        }
        for (MultipartFile image : images) {
            if (image == null || image.isEmpty()) {
                continue;
            }
            FileStorageService.StoredFile storedFile = fileStorageService.store(image, "products");
            registerFileCleanupOnRollback(storedFile);
            ProductImage productImage = new ProductImage();
            productImage.setProduct(product);
            productImage.setFileName(storedFile.name());
            productImage.setFileUrl(storedFile.url());
            productImage.setUuid(storedFile.uuid());
            productImageRepository.save(productImage);
        }
    }

    private void softDeleteImages(Long productId) {
        productImageRepository.findByProductIdAndStatus(productId, ACTIVE).forEach(image -> {
            image.setStatus(DELETED);
            image.setModifiedDate(LocalDateTime.now());
            productImageRepository.save(image);
        });
    }

    private void registerFileCleanupOnRollback(FileStorageService.StoredFile storedFile) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    fileStorageService.delete(storedFile);
                }
            }
        });
    }

    private Map<Long, List<ImageResponse>> loadImages(List<Product> products) {
        if (products.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = products.stream().map(Product::getId).toList();
        Map<Long, List<ImageResponse>> result = new HashMap<>();
        productImageRepository.findByProductIdInAndStatus(ids, ACTIVE).forEach(image ->
                result.computeIfAbsent(image.getProduct().getId(), ignored -> new ArrayList<>())
                        .add(new ImageResponse(image.getFileName(), image.getFileUrl(), image.getUuid())));
        return result;
    }

    private Map<Long, String> loadCategoryNames(List<Product> products) {
        if (products.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = products.stream().map(Product::getId).toList();
        return productCategoryRepository.findActiveWithCategoryByProductIds(ids, ACTIVE)
                .stream()
                .collect(Collectors.groupingBy(
                        productCategory -> productCategory.getProduct().getId(),
                        Collectors.mapping(productCategory -> productCategory.getCategory().getName(), Collectors.joining(", "))
                ));
    }

}
