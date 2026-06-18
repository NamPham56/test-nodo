package com.example.test_nodo.modules.product.service;

import com.example.test_nodo.common.dto.IdResponse;
import com.example.test_nodo.common.dto.SearchResponse;
import com.example.test_nodo.common.service.FileStorageService;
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
import org.mapstruct.factory.Mappers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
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
class ProductServiceTest {
    @Mock
    private ProductRepository productRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ProductCategoryRepository productCategoryRepository;
    @Mock
    private ProductImageRepository productImageRepository;
    @Mock
    private FileStorageService fileStorageService;

    private ProductService productService;

    @BeforeEach
    void setUp() {
        productService = new ProductServiceImpl(
                productRepository,
                categoryRepository,
                productCategoryRepository,
                productImageRepository,
                fileStorageService,
                Mappers.getMapper(ProductMapper.class)
        );
    }

    @Test
    void createReturnsSavedId() {
        ProductRequest request = validRequest();
        Category category = activeCategory(1L);
        when(productRepository.existsByProductCodeAndStatus("P01", "1")).thenReturn(false);
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setId(10L);
            return product;
        });
        when(categoryRepository.findAllById(any())).thenReturn(List.of(category));
        when(productCategoryRepository.findByProductId(10L)).thenReturn(List.of());

        IdResponse response = productService.create(request);

        assertThat(response.getId()).isEqualTo(10L);
        verify(productCategoryRepository).save(any(ProductCategory.class));
    }

    @Test
    void createThrowsWhenProductCodeDuplicated() {
        ProductRequest request = validRequest();
        when(productRepository.existsByProductCodeAndStatus("P01", "1")).thenReturn(true);

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCT_CODE_DUPLICATED);

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void createThrowsWhenCategoryIdsEmpty() {
        ProductRequest request = validRequest();
        request.setCategoryIds(List.of());

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCT_CATEGORY_REQUIRED);

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void createThrowsWhenCategoryIdsMissing() {
        ProductRequest request = validRequest();
        request.setCategoryIds(null);

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCT_CATEGORY_REQUIRED);

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void createThrowsWhenCategoryNotFoundOrInactive() {
        ProductRequest request = validRequest();
        Category inactiveCategory = activeCategory(1L);
        inactiveCategory.setStatus("0");
        when(categoryRepository.findAllById(any())).thenReturn(List.of(inactiveCategory));

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.CATEGORY_NOT_FOUND);

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void updateReturnsAdminAuditFields() {
        ProductRequest request = validRequest();
        Product product = product(10L);
        Category category = activeCategory(1L);
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.of(product));
        when(productRepository.existsByProductCodeAndIdNotAndStatus("P01", 10L, "1")).thenReturn(false);
        when(productRepository.save(product)).thenReturn(product);
        when(categoryRepository.findAllById(any())).thenReturn(List.of(category));
        when(productCategoryRepository.findByProductId(10L)).thenReturn(List.of());
        when(productCategoryRepository.findActiveWithCategoryByProductIds(List.of(10L), "1")).thenReturn(List.of());
        when(productImageRepository.findByProductIdInAndStatus(List.of(10L), "1")).thenReturn(List.of());

        ProductResponse response = productService.update(10L, request);

        assertThat(response.getCreatedBy()).isEqualTo("admin");
        assertThat(response.getModifiedBy()).isEqualTo("admin");
        assertThat(response.getProductCode()).isEqualTo("P01");
    }

    @Test
    void updateAllowsOnlyName() {
        ProductRequest request = new ProductRequest();
        request.setName("New product");
        Product product = product(10L);
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);
        when(productCategoryRepository.findActiveWithCategoryByProductIds(List.of(10L), "1")).thenReturn(List.of());
        when(productImageRepository.findByProductIdInAndStatus(List.of(10L), "1")).thenReturn(List.of());

        ProductResponse response = productService.update(10L, request);

        assertThat(response.getName()).isEqualTo("New product");
        assertThat(response.getProductCode()).isEqualTo("OLD");
        assertThat(response.getPrice()).isEqualTo(10.0);
        assertThat(response.getQuantity()).isEqualTo(1L);
        verify(productRepository, never()).existsByProductCodeAndIdNotAndStatus(any(), any(), any());
        verify(categoryRepository, never()).findAllById(any());
    }

    @Test
    void updateThrowsWhenNoUpdateValueProvided() {
        ProductRequest request = new ProductRequest();

        assertThatThrownBy(() -> productService.update(10L, request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.UPDATE_VALUE_REQUIRED);

        verify(productRepository, never()).findByIdAndStatus(any(), any());
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void updateThrowsWhenCategoryIdsEmpty() {
        ProductRequest request = new ProductRequest();
        request.setCategoryIds(List.of());
        Product product = product(10L);
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> productService.update(10L, request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCT_CATEGORY_REQUIRED);

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void updateThrowsWhenCategoryNotFoundOrInactiveBeforeSavingProduct() {
        ProductRequest request = new ProductRequest();
        request.setCategoryIds(List.of(1L));
        Product product = product(10L);
        Category inactiveCategory = activeCategory(1L);
        inactiveCategory.setStatus("0");
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.of(product));
        when(categoryRepository.findAllById(any())).thenReturn(List.of(inactiveCategory));

        assertThatThrownBy(() -> productService.update(10L, request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.CATEGORY_NOT_FOUND);

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void getDetailReturnsProductWithCategoriesAndImages() {
        Product product = product(10L);
        Category category = activeCategory(1L);
        ProductCategory productCategory = productCategory(product, category);
        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setFileName("product.png");
        image.setFileUrl("/uploads/products/product.png");
        image.setUuid("image-uuid");
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.of(product));
        when(productCategoryRepository.findActiveWithCategoryByProductIds(List.of(10L), "1")).thenReturn(List.of(productCategory));
        when(productImageRepository.findByProductIdInAndStatus(List.of(10L), "1")).thenReturn(List.of(image));

        ProductResponse response = productService.getDetail(10L);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getCategories()).isEqualTo("Category");
        assertThat(response.getImages()).hasSize(1);
        assertThat(response.getImages().get(0).getUuid()).isEqualTo("image-uuid");
    }

    @Test
    void getDetailThrowsWhenProductNotFound() {
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.getDetail(10L))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
    }

    @Test
    void updateThrowsWhenProductNotFound() {
        ProductRequest request = validRequest();
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(10L, request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
    }

    @Test
    void updateThrowsWhenProductCodeDuplicated() {
        ProductRequest request = validRequest();
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.of(product(10L)));
        when(productRepository.existsByProductCodeAndIdNotAndStatus("P01", 10L, "1")).thenReturn(true);

        assertThatThrownBy(() -> productService.update(10L, request))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCT_CODE_DUPLICATED);
    }

    @Test
    void updateSoftDeletesOldImagesWhenNewFilesProvided() {
        ProductRequest request = validRequest();
        MockMultipartFile image = new MockMultipartFile("image", "image.png", "image/png", "data".getBytes());
        request.setImages(List.of(image));
        Product product = product(10L);
        ProductImage oldImage = new ProductImage();
        Category category = activeCategory(1L);
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);
        when(categoryRepository.findAllById(any())).thenReturn(List.of(category));
        when(productCategoryRepository.findByProductId(10L)).thenReturn(List.of());
        when(fileStorageService.hasNewFiles(request.getImages())).thenReturn(true);
        when(productImageRepository.findByProductIdAndStatus(10L, "1")).thenReturn(List.of(oldImage));
        when(fileStorageService.store(image, "products")).thenReturn(new FileStorageService.StoredFile("image.png", "/uploads/products/image.png", "uuid"));
        when(productCategoryRepository.findActiveWithCategoryByProductIds(List.of(10L), "1")).thenReturn(List.of());
        when(productImageRepository.findByProductIdInAndStatus(List.of(10L), "1")).thenReturn(List.of());

        productService.update(10L, request);

        assertThat(oldImage.getStatus()).isEqualTo("0");
        verify(productImageRepository).save(oldImage);
        verify(productImageRepository, times(2)).save(any(ProductImage.class));
    }

    @Test
    void updateHandlesDuplicateExistingProductCategoryRows() {
        ProductRequest request = validRequest();
        Product product = product(10L);
        Category category = activeCategory(1L);
        ProductCategory deletedProductCategory = productCategory(product, category);
        deletedProductCategory.setStatus("0");
        ProductCategory activeProductCategory = productCategory(product, category);
        activeProductCategory.setStatus("1");
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.of(product));
        when(productRepository.existsByProductCodeAndIdNotAndStatus("P01", 10L, "1")).thenReturn(false);
        when(productRepository.save(product)).thenReturn(product);
        when(categoryRepository.findAllById(any())).thenReturn(List.of(category));
        when(productCategoryRepository.findByProductId(10L)).thenReturn(List.of(deletedProductCategory, activeProductCategory));
        when(productCategoryRepository.findActiveWithCategoryByProductIds(List.of(10L), "1")).thenReturn(List.of(activeProductCategory));
        when(productImageRepository.findByProductIdInAndStatus(List.of(10L), "1")).thenReturn(List.of());

        ProductResponse response = productService.update(10L, request);

        assertThat(response.getCategories()).isEqualTo("Category");
        verify(productCategoryRepository).save(activeProductCategory);
    }

    @Test
    void updateSoftDeletesRemovedCategoryAndAddsNewCategory() {
        ProductRequest request = validRequest();
        request.setCategoryIds(List.of(2L));
        Product product = product(10L);
        Category oldCategory = activeCategory(1L);
        Category newCategory = activeCategory(2L);
        newCategory.setName("New category");
        ProductCategory oldProductCategory = productCategory(product, oldCategory);
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.of(product));
        when(productRepository.existsByProductCodeAndIdNotAndStatus("P01", 10L, "1")).thenReturn(false);
        when(productRepository.save(product)).thenReturn(product);
        when(categoryRepository.findAllById(any())).thenReturn(List.of(newCategory));
        when(productCategoryRepository.findByProductId(10L)).thenReturn(List.of(oldProductCategory));
        when(productCategoryRepository.findActiveWithCategoryByProductIds(List.of(10L), "1")).thenReturn(List.of());
        when(productImageRepository.findByProductIdInAndStatus(List.of(10L), "1")).thenReturn(List.of());

        productService.update(10L, request);

        assertThat(oldProductCategory.getStatus()).isEqualTo("0");
        verify(productCategoryRepository).save(oldProductCategory);
        verify(productCategoryRepository, times(2)).save(any(ProductCategory.class));
    }

    @Test
    void softDeleteChangesStatusToDeleted() {
        Product product = product(10L);
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.of(product));

        productService.softDelete(10L);

        assertThat(product.getStatus()).isEqualTo("0");
        assertThat(product.getModifiedDate()).isNotNull();
        verify(productCategoryRepository).softDeleteActiveByProductId(any(), any(), any(), any());
        verify(productImageRepository).softDeleteActiveByProductId(any(), any(), any(), any());
        verify(productRepository).save(product);
    }

    @Test
    void softDeleteThrowsWhenProductNotFound() {
        when(productRepository.findByIdAndStatus(10L, "1")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.softDelete(10L))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.PRODUCT_NOT_FOUND);
    }

    @Test
    void searchThrowsWhenCreatedFromIsAfterCreatedTo() {
        LocalDateTime createdFrom = LocalDateTime.of(2026, 6, 17, 0, 0);
        LocalDateTime createdTo = LocalDateTime.of(2026, 6, 16, 0, 0);

        assertThatThrownBy(() -> productService.search(null, null, createdFrom, createdTo, null, 0, 10))
                .isInstanceOf(AppException.class)
                .extracting(exception -> ((AppException) exception).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREATED_RANGE);
    }

    @Test
    void searchReturnsPagedProductsWithCategoriesAndImages() {
        Product product = product(10L);
        Category category = activeCategory(1L);
        ProductCategory productCategory = productCategory(product, category);
        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setFileName("product.png");
        image.setFileUrl("/uploads/products/product.png");
        image.setUuid("image-uuid");
        when(productRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(product), org.springframework.data.domain.PageRequest.of(0, 10), 1));
        when(productCategoryRepository.findActiveWithCategoryByProductIds(List.of(10L), "1")).thenReturn(List.of(productCategory));
        when(productImageRepository.findByProductIdInAndStatus(List.of(10L), "1")).thenReturn(List.of(image));

        SearchResponse<ProductResponse> response = productService.search("Product", "OLD", null, null, 1L, 0, 10);

        assertThat(response.getData()).hasSize(1);
        assertThat(response.getData().get(0).getCategories()).isEqualTo("Category");
        assertThat(response.getData().get(0).getImages()).hasSize(1);
        assertThat(response.getPagination().getTotalElements()).isEqualTo(1);
    }

    @Test
    void exportReturnsFormattedExcelFile() throws Exception {
        Product product = product(10L);
        product.setCreatedDate(LocalDateTime.of(2026, 6, 16, 10, 30));
        product.setModifiedDate(LocalDateTime.of(2026, 6, 16, 11, 45));
        when(productRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(product));
        when(productCategoryRepository.findActiveWithCategoryByProductIds(List.of(10L), "1")).thenReturn(List.of());

        byte[] excelBytes = productService.export(null, null, null, null, null);

        assertThat(excelBytes).isNotEmpty();
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(excelBytes))) {
            assertThat(workbook.getSheetName(0)).isEqualTo("Products");
            assertThat(workbook.getSheetAt(0).getRow(0).getCell(0).getStringCellValue()).isEqualTo("ID");
            assertThat(workbook.getSheetAt(0).getRow(1).getCell(1).getStringCellValue()).isEqualTo("Product");
            assertThat(workbook.getSheetAt(0).getRow(1).getCell(5).getStringCellValue()).isEqualTo("2026-06-16 10:30:00");
            assertThat(workbook.getSheetAt(0).getPaneInformation().isFreezePane()).isTrue();
        }
    }

    private ProductRequest validRequest() {
        ProductRequest request = new ProductRequest();
        request.setName("Product");
        request.setProductCode("P01");
        request.setDescription("Description");
        request.setPrice(100.0);
        request.setQuantity(5L);
        request.setCategoryIds(List.of(1L));
        return request;
    }

    private Product product(Long id) {
        Product product = new Product();
        product.setId(id);
        product.setName("Product");
        product.setProductCode("OLD");
        product.setDescription("Old description");
        product.setPrice(10.0);
        product.setQuantity(1L);
        product.setStatus("1");
        return product;
    }

    private Category activeCategory(Long id) {
        Category category = new Category();
        category.setId(id);
        category.setName("Category");
        category.setStatus("1");
        return category;
    }

    private ProductCategory productCategory(Product product, Category category) {
        ProductCategory productCategory = new ProductCategory();
        productCategory.setProduct(product);
        productCategory.setCategory(category);
        productCategory.setStatus("1");
        return productCategory;
    }
}
