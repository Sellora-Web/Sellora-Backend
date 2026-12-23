package com.sellora.modules.catalog.api;

import com.sellora.common.PageResponse;
import com.sellora.modules.catalog.dto.CatalogDtos.CategoryListDto;
import com.sellora.modules.catalog.dto.CatalogDtos.ProductDto;
import com.sellora.modules.catalog.service.CatalogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public read-only catalog endpoints powering storefront browsing and AI chatbot grounding.
 */
@RestController
@RequestMapping("/api/v1/public/stores/{storeId}")
public class PublicCatalogController {

    private final CatalogService catalogOps;

    public PublicCatalogController(CatalogService catalogOps) {
        this.catalogOps = catalogOps;
    }

    @GetMapping("/categories")
    public CategoryListDto browseCategories(@PathVariable String storeId) {
        return catalogOps.listPublicCategories(storeId);
    }

    @GetMapping("/products")
    public PageResponse<ProductDto> browseProducts(
            @PathVariable String storeId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) Boolean availableOnly,
            @RequestParam(required = false) String q
    ) {
        return catalogOps.listPublicProducts(storeId, page, size, categoryId, availableOnly, q);
    }

    @GetMapping("/products/{productId}")
    public ProductDto viewProduct(@PathVariable String storeId, @PathVariable String productId) {
        return catalogOps.getPublicProduct(storeId, productId);
    }
}
