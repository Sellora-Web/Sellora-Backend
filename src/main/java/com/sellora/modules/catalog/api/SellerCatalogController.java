package com.sellora.modules.catalog.api;

import com.sellora.common.PageResponse;
import com.sellora.common.SecurityUtils;
import com.sellora.modules.catalog.dto.CatalogDtos.CategoryDto;
import com.sellora.modules.catalog.dto.CatalogDtos.CategoryListDto;
import com.sellora.modules.catalog.dto.CatalogDtos.CreateCategoryRequest;
import com.sellora.modules.catalog.dto.CatalogDtos.CreateProductRequest;
import com.sellora.modules.catalog.dto.CatalogDtos.ProductDto;
import com.sellora.modules.catalog.dto.CatalogDtos.ReplaceModifiersRequest;
import com.sellora.modules.catalog.dto.CatalogDtos.UpdateCategoryRequest;
import com.sellora.modules.catalog.dto.CatalogDtos.UpdateInventoryRequest;
import com.sellora.modules.catalog.dto.CatalogDtos.UpdateProductRequest;
import com.sellora.modules.catalog.service.CatalogService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Seller menu management endpoints: categories, products, modifiers and audited inventory changes.
 */
@RestController
@RequestMapping("/api/v1/seller/stores/{storeId}")
public class SellerCatalogController {

    private final CatalogService catalogOps;

    public SellerCatalogController(CatalogService catalogOps) {
        this.catalogOps = catalogOps;
    }

    @GetMapping("/categories")
    public CategoryListDto listCategories(@PathVariable String storeId) {
        return catalogOps.listSellerCategories(SecurityUtils.currentUserId(), storeId);
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryDto addCategory(
            @PathVariable String storeId,
            @Valid @RequestBody CreateCategoryRequest payload
    ) {
        return catalogOps.createCategory(SecurityUtils.currentUserId(), storeId, payload);
    }

    @PatchMapping("/categories/{categoryId}")
    public CategoryDto editCategory(
            @PathVariable String storeId,
            @PathVariable String categoryId,
            @Valid @RequestBody UpdateCategoryRequest payload
    ) {
        return catalogOps.updateCategory(SecurityUtils.currentUserId(), storeId, categoryId, payload);
    }

    @DeleteMapping("/categories/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeCategory(@PathVariable String storeId, @PathVariable String categoryId) {
        catalogOps.deleteCategory(SecurityUtils.currentUserId(), storeId, categoryId);
    }

    @GetMapping("/products")
    public PageResponse<ProductDto> listProducts(
            @PathVariable String storeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) String availability,
            @RequestParam(required = false) String q
    ) {
        return catalogOps.listSellerProducts(SecurityUtils.currentUserId(), storeId, page, size, categoryId, availability, q);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductDto addProduct(
            @PathVariable String storeId,
            @Valid @RequestBody CreateProductRequest payload
    ) {
        return catalogOps.createProduct(SecurityUtils.currentUserId(), storeId, payload);
    }

    @GetMapping("/products/{productId}")
    public ProductDto fetchProduct(@PathVariable String storeId, @PathVariable String productId) {
        return catalogOps.getSellerProduct(SecurityUtils.currentUserId(), storeId, productId);
    }

    @PatchMapping("/products/{productId}")
    public ProductDto editProduct(
            @PathVariable String storeId,
            @PathVariable String productId,
            @Valid @RequestBody UpdateProductRequest payload
    ) {
        return catalogOps.updateProduct(SecurityUtils.currentUserId(), storeId, productId, payload);
    }

    @DeleteMapping("/products/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void archiveProduct(@PathVariable String storeId, @PathVariable String productId) {
        catalogOps.deleteProduct(SecurityUtils.currentUserId(), storeId, productId);
    }

    @PutMapping("/products/{productId}/modifiers")
    public ProductDto saveProductModifiers(
            @PathVariable String storeId,
            @PathVariable String productId,
            @Valid @RequestBody ReplaceModifiersRequest payload
    ) {
        return catalogOps.replaceModifiers(SecurityUtils.currentUserId(), storeId, productId, payload);
    }

    @PatchMapping("/products/{productId}/inventory")
    public ProductDto adjustInventory(
            @PathVariable String storeId,
            @PathVariable String productId,
            @Valid @RequestBody UpdateInventoryRequest payload
    ) {
        return catalogOps.updateInventory(SecurityUtils.currentUserId(), storeId, productId, payload);
    }
}
