package com.sellora.modules.catalog;

import com.sellora.common.ApiException;
import com.sellora.modules.catalog.domain.CategoryEntity;
import com.sellora.modules.catalog.domain.InventoryLogEntity;
import com.sellora.modules.catalog.domain.ProductEntity;
import com.sellora.modules.catalog.dto.CatalogDtos.ModifierGroupInput;
import com.sellora.modules.catalog.dto.CatalogDtos.ModifierOptionInput;
import com.sellora.modules.catalog.dto.CatalogDtos.ReplaceModifiersRequest;
import com.sellora.modules.catalog.dto.CatalogDtos.UpdateInventoryRequest;
import com.sellora.modules.catalog.repository.CategoryRepository;
import com.sellora.modules.catalog.repository.InventoryLogRepository;
import com.sellora.modules.catalog.repository.ModifierGroupRepository;
import com.sellora.modules.catalog.repository.ModifierOptionRepository;
import com.sellora.modules.catalog.repository.ProductModifierGroupRepository;
import com.sellora.modules.catalog.repository.ProductRepository;
import com.sellora.modules.catalog.service.CatalogService;
import com.sellora.modules.catalog.service.InventoryService.StockItemRequest;
import com.sellora.modules.store.service.StoreQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogServiceTests {

    @Mock CategoryRepository categoryRepository;
    @Mock ProductRepository productRepository;
    @Mock ModifierGroupRepository modifierGroupRepository;
    @Mock ProductModifierGroupRepository productModifierGroupRepository;
    @Mock ModifierOptionRepository modifierOptionRepository;
    @Mock InventoryLogRepository inventoryLogRepository;
    @Mock StoreQueryService storeQueryService;

    private CatalogService catalogService;

    @BeforeEach
    void setUp() {
        catalogService = new CatalogService(
                categoryRepository,
                productRepository,
                modifierGroupRepository,
                productModifierGroupRepository,
                modifierOptionRepository,
                inventoryLogRepository,
                storeQueryService
        );
    }

    @Test
    void deleteCategoryRejectsNonEmptyCategoryWith409() {
        var cat = new CategoryEntity("cat-1", "str-1", "Drinks", null, 0, true, Instant.now());
        when(storeQueryService.hasActiveStoreAccess("usr-1", "str-1")).thenReturn(true);
        when(categoryRepository.findByIdAndStoreId("cat-1", "str-1")).thenReturn(Optional.of(cat));
        when(productRepository.existsActiveProductInCategory("cat-1", "str-1")).thenReturn(true);

        var ex = assertThrows(ApiException.class, () -> catalogService.deleteCategory("usr-1", "str-1", "cat-1"));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void replaceModifiersRejectsInvalidSingleSelectionMax() {
        var product = new ProductEntity("prd-1", "str-1", "cat-1", "Milk Tea", null, null,
                35000, "VND", 20, 5, true, "available", 0, Instant.now());
        when(storeQueryService.hasActiveStoreAccess("usr-1", "str-1")).thenReturn(true);
        when(productRepository.findByIdAndStoreId("prd-1", "str-1")).thenReturn(Optional.of(product));

        var invalidGroup = new ModifierGroupInput(
                "Size", "SINGLE", true, 1, 2, 0,
                List.of(
                        new ModifierOptionInput("M", 0L, true, true, 0),
                        new ModifierOptionInput("L", 8000L, true, false, 1)
                )
        );
        var ex = assertThrows(ApiException.class, () ->
                catalogService.replaceModifiers("usr-1", "str-1", "prd-1", new ReplaceModifiersRequest(List.of(invalidGroup))));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getStatus());
        assertTrue(!ex.getFieldErrors().isEmpty());
    }

    @Test
    void updateInventoryWritesAuditLogAndReflectsNewStock() {
        var product = new ProductEntity("prd-1", "str-1", "cat-1", "Bun Bo", null, null,
                55000, "VND", 10, 5, true, "available", 0, Instant.now());
        when(storeQueryService.hasActiveStoreAccess("usr-1", "str-1")).thenReturn(true);
        when(productRepository.findByIdAndStoreId("prd-1", "str-1")).thenReturn(Optional.of(product));
        when(productModifierGroupRepository.findByProductIdOrderBySortOrderAsc("prd-1")).thenReturn(List.of());

        var updated = catalogService.updateInventory("usr-1", "str-1", "prd-1",
                new UpdateInventoryRequest(25, "available", 5, "Morning restock"));

        assertEquals(25, updated.stockQuantity());
        var logCaptor = ArgumentCaptor.forClass(InventoryLogEntity.class);
        verify(inventoryLogRepository).save(logCaptor.capture());
        assertEquals(15, logCaptor.getValue().getDeltaQuantity());
        assertEquals(25, logCaptor.getValue().getBalanceAfter());
        assertEquals("manual_adjust", logCaptor.getValue().getReason());
    }

    @Test
    void archiveProductSoftDeletesWithoutRemovingRow() {
        var product = new ProductEntity("prd-1", "str-1", "cat-1", "Old Dish", null, null,
                40000, "VND", 5, 2, true, "available", 0, Instant.now());
        when(storeQueryService.hasActiveStoreAccess("usr-1", "str-1")).thenReturn(true);
        when(productRepository.findByIdAndStoreId("prd-1", "str-1")).thenReturn(Optional.of(product));

        catalogService.deleteProduct("usr-1", "str-1", "prd-1");
        assertEquals("archived", product.getAvailability());
    }

    @Test
    void reserveStockThrowsConflictWhenAtomicUpdateReturnsZero() {
        when(productRepository.reserveStockAtomic(eq("prd-1"), eq("str-1"), eq(5), any())).thenReturn(0);

        var ex = assertThrows(ApiException.class, () ->
                catalogService.reserveStock("ord-100", List.of(new StockItemRequest("str-1", "prd-1", 5))));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void reserveStockWritesOrderReserveLogOnSuccess() {
        var product = new ProductEntity("prd-1", "str-1", "cat-1", "Bun Bo", null, null,
                55000, "VND", 10, 5, true, "available", 0, Instant.now());
        when(productRepository.reserveStockAtomic(eq("prd-1"), eq("str-1"), eq(2), any())).thenReturn(1);
        when(productRepository.findByIdAndStoreId("prd-1", "str-1")).thenReturn(Optional.of(product));

        catalogService.reserveStock("ord-101", List.of(new StockItemRequest("str-1", "prd-1", 2)));
        verify(inventoryLogRepository).save(any(InventoryLogEntity.class));
    }
}
