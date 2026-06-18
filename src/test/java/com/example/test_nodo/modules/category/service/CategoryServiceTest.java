package com.example.test_nodo.modules.category.service;

import com.example.test_nodo.common.dto.IdResponse;
import com.example.test_nodo.common.dto.SearchResponse;
import com.example.test_nodo.common.service.FileStorageService;
import com.example.test_nodo.exception.AppException;
import com.example.test_nodo.exception.ErrorCode;
import com.example.test_nodo.modules.category.dto.CategoryRequest;
import com.example.test_nodo.modules.category.dto.CategoryResponse;
import com.example.test_nodo.modules.category.entity.Category;
import com.example.test_nodo.modules.category.entity.CategoryImage;
import com.example.test_nodo.modules.category.repository.CategoryImageRepository;
import com.example.test_nodo.modules.category.repository.CategoryRepository;
import com.example.test_nodo.modules.product.repository.ProductCategoryRepository;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private CategoryImageRepository categoryImageRepository;
    @Mock
    private ProductCategoryRepository productCategoryRepository;
    @Mock
    private FileStorageService fileStorageService;

    private CategoryService categoryService;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryServiceImpl(categoryRepository, categoryImageRepository, productCategoryRepository, fileStorageService);
    }

    @Test
    void createReturnsSavedId() {
        CategoryRequest request = validRequest();
        when(categoryRepository.existsByCategoryCodeAndStatus("C01", "1")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category category = invocation.getArgument(0);
            category.setId(20L);
            return category;
        });

        IdResponse response = categoryService.create(request);

        assertThat(response.getId()).isEqualTo(20L);
    }

    @Test
    void createThrowsWhenCategoryCodeDuplicated() {
        CategoryRequest request = validRequest();
        when(categoryRepository.existsByCategoryCodeAndStatus("C01", "1")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.create(request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.CATEGORY_CODE_DUPLICATED);

        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void updateReturnsAdminAuditFields() {
        CategoryRequest request = validRequest();
        Category category = category(20L);
        when(categoryRepository.findByIdAndStatus(20L, "1")).thenReturn(Optional.of(category));
        when(categoryRepository.existsByCategoryCodeAndIdNotAndStatus("C01", 20L, "1")).thenReturn(false);
        when(categoryRepository.save(category)).thenReturn(category);
        when(categoryImageRepository.findByCategoryIdInAndStatus(List.of(20L), "1")).thenReturn(List.of());

        CategoryResponse response = categoryService.update(20L, request);

        assertThat(response.getCreatedBy()).isEqualTo("admin");
        assertThat(response.getModifiedBy()).isEqualTo("admin");
        assertThat(response.getCategoryCode()).isEqualTo("C01");
    }

    @Test
    void updateAllowsOnlyName() {
        CategoryRequest request = new CategoryRequest();
        request.setName("New category");
        Category category = category(20L);
        when(categoryRepository.findByIdAndStatus(20L, "1")).thenReturn(Optional.of(category));
        when(categoryRepository.save(category)).thenReturn(category);
        when(categoryImageRepository.findByCategoryIdInAndStatus(List.of(20L), "1")).thenReturn(List.of());

        CategoryResponse response = categoryService.update(20L, request);

        assertThat(response.getName()).isEqualTo("New category");
        assertThat(response.getCategoryCode()).isEqualTo("OLD");
        verify(categoryRepository, never()).existsByCategoryCodeAndIdNotAndStatus(any(), any(), any());
    }

    @Test
    void updateThrowsWhenNoUpdateValueProvided() {
        CategoryRequest request = new CategoryRequest();

        assertThatThrownBy(() -> categoryService.update(20L, request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.UPDATE_VALUE_REQUIRED);

        verify(categoryRepository, never()).findByIdAndStatus(any(), any());
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void getDetailReturnsCategoryWithImages() {
        Category category = category(20L);
        CategoryImage image = new CategoryImage();
        image.setCategory(category);
        image.setFileName("shirt.png");
        image.setFileUrl("/uploads/categories/shirt.png");
        image.setUuid("image-uuid");
        when(categoryRepository.findByIdAndStatus(20L, "1")).thenReturn(Optional.of(category));
        when(categoryImageRepository.findByCategoryIdInAndStatus(List.of(20L), "1")).thenReturn(List.of(image));

        CategoryResponse response = categoryService.getDetail(20L);

        assertThat(response.getId()).isEqualTo(20L);
        assertThat(response.getCategoryCode()).isEqualTo("OLD");
        assertThat(response.getImages()).hasSize(1);
        assertThat(response.getImages().get(0).getUuid()).isEqualTo("image-uuid");
    }

    @Test
    void getDetailThrowsWhenCategoryNotFound() {
        when(categoryRepository.findByIdAndStatus(20L, "1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.getDetail(20L))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.CATEGORY_NOT_FOUND);
    }

    @Test
    void updateThrowsWhenCategoryNotFound() {
        CategoryRequest request = validRequest();
        when(categoryRepository.findByIdAndStatus(20L, "1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.update(20L, request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.CATEGORY_NOT_FOUND);
    }

    @Test
    void updateThrowsWhenCategoryCodeDuplicated() {
        CategoryRequest request = validRequest();
        when(categoryRepository.findByIdAndStatus(20L, "1")).thenReturn(Optional.of(category(20L)));
        when(categoryRepository.existsByCategoryCodeAndIdNotAndStatus("C01", 20L, "1")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.update(20L, request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.CATEGORY_CODE_DUPLICATED);
    }

    @Test
    void updateSoftDeletesOldImagesWhenNewFilesProvided() {
        CategoryRequest request = validRequest();
        MockMultipartFile image = new MockMultipartFile("image", "image.png", "image/png", "data".getBytes());
        request.setImages(List.of(image));
        Category category = category(20L);
        CategoryImage oldImage = new CategoryImage();
        when(categoryRepository.findByIdAndStatus(20L, "1")).thenReturn(Optional.of(category));
        when(categoryRepository.save(category)).thenReturn(category);
        when(fileStorageService.hasNewFiles(request.getImages())).thenReturn(true);
        when(categoryImageRepository.findByCategoryIdAndStatus(20L, "1")).thenReturn(List.of(oldImage));
        when(fileStorageService.store(image, "categories")).thenReturn(new FileStorageService.StoredFile("image.png", "/uploads/categories/image.png", "uuid"));
        when(categoryImageRepository.findByCategoryIdInAndStatus(List.of(20L), "1")).thenReturn(List.of());

        categoryService.update(20L, request);

        assertThat(oldImage.getStatus()).isEqualTo("0");
        verify(categoryImageRepository).save(oldImage);
        verify(categoryImageRepository, times(2)).save(any(CategoryImage.class));
    }

    @Test
    void softDeleteChangesStatusToDeleted() {
        Category category = category(20L);
        when(categoryRepository.findByIdAndStatus(20L, "1")).thenReturn(Optional.of(category));
        when(productCategoryRepository.existsActiveProductUsingOnlyCategory(20L, "1")).thenReturn(false);

        categoryService.softDelete(20L);

        assertThat(category.getStatus()).isEqualTo("0");
        assertThat(category.getModifiedDate()).isNotNull();
        verify(productCategoryRepository).softDeleteActiveByCategoryId(any(), any(), any(), any());
        verify(categoryImageRepository).softDeleteActiveByCategoryId(any(), any(), any(), any());
        verify(categoryRepository).save(category);
    }

    @Test
    void softDeleteThrowsWhenActiveProductOnlyUsesThisCategory() {
        Category category = category(20L);
        when(categoryRepository.findByIdAndStatus(20L, "1")).thenReturn(Optional.of(category));
        when(productCategoryRepository.existsActiveProductUsingOnlyCategory(20L, "1")).thenReturn(true);

        assertThatThrownBy(() -> categoryService.softDelete(20L))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.CATEGORY_IN_USE_BY_ONLY_CATEGORY_PRODUCTS);

        verify(productCategoryRepository, never()).softDeleteActiveByCategoryId(any(), any(), any(), any());
        verify(categoryRepository, never()).save(any(Category.class));
    }

    @Test
    void softDeleteThrowsWhenCategoryNotFound() {
        when(categoryRepository.findByIdAndStatus(20L, "1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.softDelete(20L))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.CATEGORY_NOT_FOUND);
    }

    @Test
    void searchThrowsWhenCreatedFromIsAfterCreatedTo() {
        LocalDateTime createdFrom = LocalDateTime.of(2026, 6, 17, 0, 0);
        LocalDateTime createdTo = LocalDateTime.of(2026, 6, 16, 0, 0);

        assertThatThrownBy(() -> categoryService.search(null, null, createdFrom, createdTo, 0, 10))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREATED_RANGE);
    }

    @Test
    void searchReturnsPagedCategoriesWithImages() {
        Category category = category(20L);
        CategoryImage image = new CategoryImage();
        image.setCategory(category);
        image.setFileName("category.png");
        image.setFileUrl("/uploads/categories/category.png");
        image.setUuid("image-uuid");
        when(categoryRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(category), org.springframework.data.domain.PageRequest.of(0, 10), 1));
        when(categoryImageRepository.findByCategoryIdInAndStatus(List.of(20L), "1")).thenReturn(List.of(image));

        SearchResponse<CategoryResponse> response = categoryService.search("Old", "OLD", null, null, 0, 10);

        assertThat(response.getData()).hasSize(1);
        assertThat(response.getData().get(0).getImages()).hasSize(1);
        assertThat(response.getPagination().getTotalElements()).isEqualTo(1);
    }

    @Test
    void exportReturnsFormattedExcelFile() throws Exception {
        Category category = category(20L);
        category.setCreatedDate(LocalDateTime.of(2026, 6, 16, 8, 15));
        category.setModifiedDate(LocalDateTime.of(2026, 6, 16, 9, 20));
        when(categoryRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(category));

        byte[] excelBytes = categoryService.export(null, null, null, null);

        assertThat(excelBytes).isNotEmpty();
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(excelBytes))) {
            assertThat(workbook.getSheetName(0)).isEqualTo("Categories");
            assertThat(workbook.getSheetAt(0).getRow(0).getCell(0).getStringCellValue()).isEqualTo("ID");
            assertThat(workbook.getSheetAt(0).getRow(1).getCell(1).getStringCellValue()).isEqualTo("Old category");
            assertThat(workbook.getSheetAt(0).getRow(1).getCell(4).getStringCellValue()).isEqualTo("2026-06-16 08:15:00");
            assertThat(workbook.getSheetAt(0).getRow(1).getCell(6).getStringCellValue()).isEqualTo("admin");
            assertThat(workbook.getSheetAt(0).getPaneInformation().isFreezePane()).isTrue();
        }
    }

    private CategoryRequest validRequest() {
        CategoryRequest request = new CategoryRequest();
        request.setName("Category");
        request.setCategoryCode("C01");
        request.setDescription("Description");
        return request;
    }

    private Category category(Long id) {
        Category category = new Category();
        category.setId(id);
        category.setName("Old category");
        category.setCategoryCode("OLD");
        category.setDescription("Old description");
        category.setStatus("1");
        return category;
    }
}
