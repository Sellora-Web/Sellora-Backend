package com.sellora.modules.catalog.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class CatalogDtos {
    private CatalogDtos() {
    }

    public record CategoryDto(
            String categoryId,
            String storeId,
            String name,
            String description,
            int sortOrder,
            boolean active,
            Instant createdAt
    ) {
    }

    public record CategoryListDto(List<CategoryDto> items) {
    }

    public record CreateCategoryRequest(
            @NotBlank @Size(min = 1, max = 100) String name,
            @Size(max = 500) String description,
            @Min(0) Integer sortOrder,
            Boolean active
    ) {
    }

    public record UpdateCategoryRequest(
            @Size(min = 1, max = 100) String name,
            @Size(max = 500) String description,
            @Min(0) Integer sortOrder,
            Boolean active
    ) {
    }

    public record ModifierOptionDto(
            String optionId,
            String name,
            long priceDeltaMinor,
            boolean available,
            boolean isDefault,
            int sortOrder
    ) {
    }

    public record ModifierGroupDto(
            String groupId,
            String name,
            String selectionType,
            boolean required,
            int minSelect,
            int maxSelect,
            int sortOrder,
            List<ModifierOptionDto> options
    ) {
    }

    public record ModifierOptionInput(
            @NotBlank @Size(min = 1, max = 80) String name,
            @Min(0) Long priceDeltaMinor,
            Boolean available,
            Boolean isDefault,
            @Min(0) Integer sortOrder
    ) {
    }

    public record ModifierGroupInput(
            @NotBlank @Size(min = 1, max = 80) String name,
            @NotBlank @Pattern(regexp = "SINGLE|MULTIPLE") String selectionType,
            Boolean required,
            @Min(0) Integer minSelect,
            @Min(1) Integer maxSelect,
            @Min(0) Integer sortOrder,
            @NotEmpty @Valid List<ModifierOptionInput> options
    ) {
    }

    public record ReplaceModifiersRequest(
            @NotNull @Valid List<ModifierGroupInput> groups
    ) {
    }

    public record ProductDto(
            String productId,
            String storeId,
            String categoryId,
            String name,
            String publishedDescription,
            String imageUrl,
            long priceMinor,
            String currency,
            int stockQuantity,
            int reservedQuantity,
            int availableStock,
            int lowStockThreshold,
            boolean allowNote,
            String availability,
            int sortOrder,
            List<ModifierGroupDto> modifierGroups,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    public record CreateProductRequest(
            @NotBlank String categoryId,
            @NotBlank @Size(min = 1, max = 150) String name,
            @Size(max = 2000) String publishedDescription,
            @Size(max = 1000) String imageUrl,
            @NotNull @Min(0) Long priceMinor,
            @Min(0) Integer stockQuantity,
            @Min(0) Integer lowStockThreshold,
            Boolean allowNote,
            @Pattern(regexp = "available|out_of_stock|hidden") String availability,
            @Min(0) Integer sortOrder,
            @Valid List<ModifierGroupInput> modifierGroups
    ) {
    }

    public record UpdateProductRequest(
            String categoryId,
            @Size(min = 1, max = 150) String name,
            @Size(max = 2000) String publishedDescription,
            @Size(max = 1000) String imageUrl,
            @Min(0) Long priceMinor,
            @Min(0) Integer lowStockThreshold,
            Boolean allowNote,
            @Pattern(regexp = "available|out_of_stock|hidden") String availability,
            @Min(0) Integer sortOrder
    ) {
    }

    public record UpdateInventoryRequest(
            @NotNull @Min(0) Integer stockQuantity,
            @Pattern(regexp = "available|out_of_stock|hidden") String availability,
            @Min(0) Integer lowStockThreshold,
            @Size(max = 255) String reason
    ) {
    }
}
