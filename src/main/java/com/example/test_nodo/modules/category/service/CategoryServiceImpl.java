package com.example.test_nodo.modules.category.service;

import com.example.test_nodo.common.dto.IdResponse;
import com.example.test_nodo.common.dto.ImageResponse;
import com.example.test_nodo.common.dto.PageResponse;
import com.example.test_nodo.common.dto.SearchResponse;
import com.example.test_nodo.common.service.FileStorageService;
import com.example.test_nodo.common.util.ExcelExportUtils;
import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;
import com.example.test_nodo.modules.category.dto.CategoryRequest;
import com.example.test_nodo.modules.category.dto.CategoryResponse;
import com.example.test_nodo.modules.category.entity.Category;
import com.example.test_nodo.modules.category.entity.CategoryImage;
import com.example.test_nodo.modules.category.repository.CategoryImageRepository;
import com.example.test_nodo.modules.category.repository.CategoryRepository;
import com.example.test_nodo.modules.product.repository.ProductCategoryRepository;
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
import java.util.List;
import java.util.Map;

@Service
public class CategoryServiceImpl implements CategoryService {
    private static final String ACTIVE = "1";
    private static final String DELETED = "0";
    private static final String ADMIN = "admin";
    private static final char LIKE_ESCAPE = '\\';
    private static final List<String> EXPORT_HEADERS = List.of("ID", "Tên", "Mã", "Mô tả", "Ngày tạo", "Ngày sửa", "Người tạo", "Người sửa");

    private final CategoryRepository categoryRepository;
    private final CategoryImageRepository categoryImageRepository;
    private final ProductCategoryRepository productCategoryRepository;
    private final FileStorageService fileStorageService;

    public CategoryServiceImpl(CategoryRepository categoryRepository,
                               CategoryImageRepository categoryImageRepository,
                               ProductCategoryRepository productCategoryRepository,
                               FileStorageService fileStorageService) {
        this.categoryRepository = categoryRepository;
        this.categoryImageRepository = categoryImageRepository;
        this.productCategoryRepository = productCategoryRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional
    @Override
    public IdResponse create(CategoryRequest request) {
        if (categoryRepository.existsByCategoryCodeAndStatus(request.getCategoryCode(), ACTIVE)) {
            throw new AppException(ErrorCode.CATEGORY_CODE_DUPLICATED);
        }

        Category category = new Category();
        applyRequest(category, request);
        Category saved = categoryRepository.save(category);
        saveImages(saved, request.getImages());
        return new IdResponse(saved.getId());
    }

    @Transactional(readOnly = true)
    @Override
    public SearchResponse<CategoryResponse> search(String name, String categoryCode, LocalDateTime createdFrom,
                                                   LocalDateTime createdTo, int page, int size) {
        validateCreatedRange(createdFrom, createdTo);
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdDate"));
        Page<Category> result = categoryRepository.findAll(buildSpec(name, categoryCode, createdFrom, createdTo), pageable);
        Map<Long, List<ImageResponse>> imageMap = loadImages(result.getContent());
        List<CategoryResponse> data = result.getContent().stream()
                .map(category -> toResponse(category, imageMap.getOrDefault(category.getId(), List.of())))
                .toList();
        return new SearchResponse<>(data, new PageResponse(result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.hasNext(), result.hasPrevious()));
    }

    @Transactional(readOnly = true)
    @Override
    public CategoryResponse getDetail(Long id) {
        Category category = categoryRepository.findByIdAndStatus(id, ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));
        return toResponse(category, loadImages(List.of(category)).getOrDefault(id, List.of()));
    }

    @Transactional
    @Override
    public CategoryResponse update(Long id, CategoryRequest request) {
        boolean hasNewImages = fileStorageService.hasNewFiles(request.getImages());
        if (!hasUpdateValue(request, hasNewImages)) {
            throw new AppException(ErrorCode.UPDATE_VALUE_REQUIRED);
        }

        Category category = categoryRepository.findByIdAndStatus(id, ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));
        if (request.getCategoryCode() != null
                && categoryRepository.existsByCategoryCodeAndIdNotAndStatus(request.getCategoryCode(), id, ACTIVE)) {
            throw new AppException(ErrorCode.CATEGORY_CODE_DUPLICATED);
        }

        applyUpdateRequest(category, request);
        if (hasNewImages) {
            softDeleteImages(id);
            saveImages(category, request.getImages());
        }
        Category saved = categoryRepository.save(category);
        return toResponse(saved, loadImages(List.of(saved)).getOrDefault(saved.getId(), List.of()));
    }

    @Transactional
    @Override
    public void softDelete(Long id) {
        Category category = categoryRepository.findByIdAndStatus(id, ACTIVE)
                .orElseThrow(() -> new AppException(ErrorCode.CATEGORY_NOT_FOUND));
        if (productCategoryRepository.existsActiveProductUsingOnlyCategory(id, ACTIVE)) {
            throw new AppException(ErrorCode.CATEGORY_IN_USE_BY_ONLY_CATEGORY_PRODUCTS);
        }

        LocalDateTime now = LocalDateTime.now();
        productCategoryRepository.softDeleteActiveByCategoryId(id, ACTIVE, DELETED, now);
        categoryImageRepository.softDeleteActiveByCategoryId(id, ACTIVE, DELETED, now);
        category.setStatus(DELETED);
        category.setModifiedDate(now);
        categoryRepository.save(category);
    }

    @Transactional(readOnly = true)
    @Override
    public byte[] export(String name, String categoryCode, LocalDateTime createdFrom, LocalDateTime createdTo) {
        validateCreatedRange(createdFrom, createdTo);
        List<Category> categories = categoryRepository.findAll(
                buildSpec(name, categoryCode, createdFrom, createdTo),
                Sort.by(Sort.Direction.DESC, "createdDate")
        );
        List<List<Object>> rows = categories.stream()
                .map(category -> Arrays.<Object>asList(
                        category.getId(),
                        category.getName(),
                        category.getCategoryCode(),
                        category.getDescription(),
                        category.getCreatedDate(),
                        category.getModifiedDate(),
                        ADMIN,
                        ADMIN
                ))
                .toList();
        return ExcelExportUtils.export("Categories", EXPORT_HEADERS, rows);
    }

    private void applyRequest(Category category, CategoryRequest request) {
        category.setName(request.getName());
        category.setCategoryCode(request.getCategoryCode());
        category.setDescription(request.getDescription());
        category.setStatus(ACTIVE);
    }

    private void applyUpdateRequest(Category category, CategoryRequest request) {
        if (request.getName() != null) {
            category.setName(request.getName());
        }
        if (request.getCategoryCode() != null) {
            category.setCategoryCode(request.getCategoryCode());
        }
        if (request.getDescription() != null) {
            category.setDescription(request.getDescription());
        }
        category.setStatus(ACTIVE);
    }

    private Specification<Category> buildSpec(String name, String categoryCode, LocalDateTime createdFrom, LocalDateTime createdTo) {
        return (root, query, builder) -> {
            String normalizedName = normalizeSearchText(name);
            String normalizedCategoryCode = normalizeSearchText(categoryCode);
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("status"), ACTIVE));
            if (normalizedName != null) {
                predicates.add(builder.like(builder.lower(root.get("name")), containsLikePattern(normalizedName), LIKE_ESCAPE));
            }
            if (normalizedCategoryCode != null) {
                predicates.add(builder.like(builder.lower(root.get("categoryCode")), containsLikePattern(normalizedCategoryCode), LIKE_ESCAPE));
            }
            if (createdFrom != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("createdDate"), createdFrom));
            }
            if (createdTo != null) {
                predicates.add(builder.lessThanOrEqualTo(root.get("createdDate"), createdTo));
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

    private boolean hasUpdateValue(CategoryRequest request, boolean hasNewImages) {
        return request.getName() != null
                || request.getCategoryCode() != null
                || request.getDescription() != null
                || hasNewImages;
    }

    private void saveImages(Category category, List<MultipartFile> images) {
        if (!fileStorageService.hasNewFiles(images)) {
            return;
        }
        for (MultipartFile image : images) {
            if (image == null || image.isEmpty()) {
                continue;
            }
            FileStorageService.StoredFile storedFile = fileStorageService.store(image, "categories");
            registerFileCleanupOnRollback(storedFile);
            CategoryImage categoryImage = new CategoryImage();
            categoryImage.setCategory(category);
            categoryImage.setFileName(storedFile.name());
            categoryImage.setFileUrl(storedFile.url());
            categoryImage.setUuid(storedFile.uuid());
            categoryImageRepository.save(categoryImage);
        }
    }

    private void softDeleteImages(Long categoryId) {
        categoryImageRepository.findByCategoryIdAndStatus(categoryId, ACTIVE).forEach(image -> {
            image.setStatus(DELETED);
            image.setModifiedDate(LocalDateTime.now());
            categoryImageRepository.save(image);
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

    private Map<Long, List<ImageResponse>> loadImages(List<Category> categories) {
        if (categories.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = categories.stream().map(Category::getId).toList();
        Map<Long, List<ImageResponse>> result = new HashMap<>();
        categoryImageRepository. findByCategoryIdInAndStatus(ids, ACTIVE).forEach(image ->
                result.computeIfAbsent(image.getCategory().getId(), ignored -> new ArrayList<>())
                        .add(new ImageResponse(image.getFileName(), image.getFileUrl(), image.getUuid())));
        return result;
    }

    private CategoryResponse toResponse(Category category, List<ImageResponse> images) {
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .categoryCode(category.getCategoryCode())
                .description(category.getDescription())
                .status(category.getStatus())
                .images(images)
                .createdDate(category.getCreatedDate())
                .modifiedDate(category.getModifiedDate())
                .createdBy(ADMIN)
                .modifiedBy(ADMIN)
                .build();
    }
}
