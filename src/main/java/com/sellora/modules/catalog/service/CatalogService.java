package com.sellora.modules.catalog.service;

import com.sellora.common.ApiException;
import com.sellora.common.ErrorResponse.FieldErrorItem;
import com.sellora.common.IdGenerator;
import com.sellora.common.PageResponse;
import com.sellora.modules.catalog.domain.CategoryEntity;
import com.sellora.modules.catalog.domain.InventoryLogEntity;
import com.sellora.modules.catalog.domain.ModifierGroupEntity;
import com.sellora.modules.catalog.domain.ModifierOptionEntity;
import com.sellora.modules.catalog.domain.ProductEntity;
import com.sellora.modules.catalog.domain.ProductModifierGroupEntity;
import com.sellora.modules.catalog.dto.CatalogDtos.CategoryDto;
import com.sellora.modules.catalog.dto.CatalogDtos.CategoryListDto;
import com.sellora.modules.catalog.dto.CatalogDtos.CreateCategoryRequest;
import com.sellora.modules.catalog.dto.CatalogDtos.CreateProductRequest;
import com.sellora.modules.catalog.dto.CatalogDtos.ModifierGroupDto;
import com.sellora.modules.catalog.dto.CatalogDtos.ModifierGroupInput;
import com.sellora.modules.catalog.dto.CatalogDtos.ModifierOptionDto;
import com.sellora.modules.catalog.dto.CatalogDtos.ModifierOptionInput;
import com.sellora.modules.catalog.dto.CatalogDtos.ProductDto;
import com.sellora.modules.catalog.dto.CatalogDtos.ReplaceModifiersRequest;
import com.sellora.modules.catalog.dto.CatalogDtos.UpdateCategoryRequest;
import com.sellora.modules.catalog.dto.CatalogDtos.UpdateInventoryRequest;
import com.sellora.modules.catalog.dto.CatalogDtos.UpdateProductRequest;
import com.sellora.modules.catalog.repository.CategoryRepository;
import com.sellora.modules.catalog.repository.InventoryLogRepository;
import com.sellora.modules.catalog.repository.ModifierGroupRepository;
import com.sellora.modules.catalog.repository.ModifierOptionRepository;
import com.sellora.modules.catalog.repository.ProductModifierGroupRepository;
import com.sellora.modules.catalog.repository.ProductRepository;
import com.sellora.modules.store.service.StoreQueryService;
import com.sellora.modules.store.service.StoreQueryService.StoreSnapshot;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class CatalogService implements InventoryService, CatalogQueryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ModifierGroupRepository modifierGroupRepository;
    private final ProductModifierGroupRepository productModifierGroupRepository;
    private final ModifierOptionRepository modifierOptionRepository;
    private final InventoryLogRepository inventoryLogRepository;
    private final StoreQueryService storeQueryService;

    public CatalogService(
            CategoryRepository categoryRepository,
            ProductRepository productRepository,
            ModifierGroupRepository modifierGroupRepository,
            ProductModifierGroupRepository productModifierGroupRepository,
            ModifierOptionRepository modifierOptionRepository,
            InventoryLogRepository inventoryLogRepository,
            StoreQueryService storeQueryService
    ) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.modifierGroupRepository = modifierGroupRepository;
        this.productModifierGroupRepository = productModifierGroupRepository;
        this.modifierOptionRepository = modifierOptionRepository;
        this.inventoryLogRepository = inventoryLogRepository;
        this.storeQueryService = storeQueryService;
    }

    // ---------- Seller Categories ----------

    @Transactional(readOnly = true)
    public CategoryListDto listSellerCategories(String userId, String storeId) {
        requireStoreAccess(userId, storeId);
        List<CategoryDto> items = categoryRepository.findByStoreIdOrderBySortOrderAscNameAsc(storeId)
                .stream().map(this::toCategoryDto).toList();
        return new CategoryListDto(items);
    }

    @Transactional
    public CategoryDto createCategory(String userId, String storeId, CreateCategoryRequest req) {
        requireStoreAccess(userId, storeId);
        Instant now = Instant.now();
        var entity = new CategoryEntity(
                IdGenerator.nextId("cat"),
                storeId,
                req.name().trim(),
                trimOrNull(req.description()),
                req.sortOrder() != null ? req.sortOrder() : 0,
                req.active() == null || req.active(),
                now
        );
        return toCategoryDto(categoryRepository.save(entity));
    }

    @Transactional
    public CategoryDto updateCategory(String userId, String storeId, String categoryId, UpdateCategoryRequest req) {
        requireStoreAccess(userId, storeId);
        CategoryEntity category = findCategoryOr404(categoryId, storeId);
        category.edit(
                trimOrNull(req.name()),
                trimOrNull(req.description()),
                req.sortOrder(),
                req.active(),
                Instant.now()
        );
        return toCategoryDto(category);
    }

    @Transactional
    public void deleteCategory(String userId, String storeId, String categoryId) {
        requireStoreAccess(userId, storeId);
        CategoryEntity category = findCategoryOr404(categoryId, storeId);
        if (productRepository.existsActiveProductInCategory(categoryId, storeId)) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "category_not_empty",
                    "Cannot delete a category that still contains non-archived products."
            );
        }
        categoryRepository.delete(category);
    }

    // ---------- Seller Products & Modifiers ----------

    @Transactional(readOnly = true)
    public PageResponse<ProductDto> listSellerProducts(
            String userId,
            String storeId,
            int page,
            int size,
            String categoryId,
            String availability,
            String query
    ) {
        requireStoreAccess(userId, storeId);
        return queryProducts(storeId, page, size, categoryId, availability, query, false);
    }

    @Transactional
    public ProductDto createProduct(String userId, String storeId, CreateProductRequest req) {
        requireStoreAccess(userId, storeId);
        StoreSnapshot store = storeQueryService.findStore(storeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "Store not found."));
        findCategoryOr404(req.categoryId(), storeId);

        if (req.modifierGroups() != null) {
            validateModifierGroups(req.modifierGroups());
        }

        Instant now = Instant.now();
        int stock = req.stockQuantity() != null ? req.stockQuantity() : 0;
        var product = new ProductEntity(
                IdGenerator.nextId("prd"),
                storeId,
                req.categoryId(),
                req.name().trim(),
                trimOrNull(req.publishedDescription()),
                trimOrNull(req.imageUrl()),
                req.priceMinor(),
                store.currency(),
                stock,
                req.lowStockThreshold() != null ? req.lowStockThreshold() : 5,
                req.allowNote() == null || req.allowNote(),
                req.availability() != null ? req.availability() : "available",
                req.sortOrder() != null ? req.sortOrder() : 0,
                now
        );
        productRepository.save(product);

        if (stock > 0) {
            inventoryLogRepository.save(new InventoryLogEntity(
                    IdGenerator.nextId("inv"),
                    product.getId(),
                    userId,
                    stock,
                    stock,
                    InventoryLogEntity.REASON_MANUAL_ADJUST,
                    null,
                    "Initial stock",
                    now
            ));
        }

        List<ModifierGroupDto> modifiers = List.of();
        if (req.modifierGroups() != null && !req.modifierGroups().isEmpty()) {
            modifiers = saveModifierGroups(storeId, product.getId(), req.modifierGroups());
        }
        return toProductDto(product, modifiers);
    }

    @Transactional(readOnly = true)
    public ProductDto getSellerProduct(String userId, String storeId, String productId) {
        requireStoreAccess(userId, storeId);
        ProductEntity product = findProductOr404(productId, storeId);
        return toProductDto(product, loadModifiers(product.getId()));
    }

    @Transactional
    public ProductDto updateProduct(String userId, String storeId, String productId, UpdateProductRequest req) {
        requireStoreAccess(userId, storeId);
        ProductEntity product = findProductOr404(productId, storeId);
        if (req.categoryId() != null) {
            findCategoryOr404(req.categoryId(), storeId);
        }
        product.updateDetails(
                req.categoryId(),
                trimOrNull(req.name()),
                trimOrNull(req.publishedDescription()),
                trimOrNull(req.imageUrl()),
                req.priceMinor(),
                req.lowStockThreshold(),
                req.allowNote(),
                req.availability(),
                req.sortOrder(),
                Instant.now()
        );
        return toProductDto(product, loadModifiers(product.getId()));
    }

    @Transactional
    public void deleteProduct(String userId, String storeId, String productId) {
        requireStoreAccess(userId, storeId);
        ProductEntity product = findProductOr404(productId, storeId);
        product.archive(Instant.now());
    }

    @Transactional
    public ProductDto replaceModifiers(String userId, String storeId, String productId, ReplaceModifiersRequest req) {
        requireStoreAccess(userId, storeId);
        ProductEntity product = findProductOr404(productId, storeId);
        validateModifierGroups(req.groups());

        clearModifiers(productId);
        List<ModifierGroupDto> saved = saveModifierGroups(storeId, productId, req.groups());
        return toProductDto(product, saved);
    }

    @Transactional
    public ProductDto updateInventory(String userId, String storeId, String productId, UpdateInventoryRequest req) {
        requireStoreAccess(userId, storeId);
        ProductEntity product = findProductOr404(productId, storeId);
        if (req.stockQuantity() < product.getReservedQuantity()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "stock_below_reserved",
                    "stockQuantity cannot be lower than currently reservedQuantity (" + product.getReservedQuantity() + ")."
            );
        }
        int delta = req.stockQuantity() - product.getStockQuantity();
        Instant now = Instant.now();
        product.applyInventory(req.stockQuantity(), req.availability(), req.lowStockThreshold(), now);
        inventoryLogRepository.save(new InventoryLogEntity(
                IdGenerator.nextId("inv"),
                product.getId(),
                userId,
                delta,
                req.stockQuantity(),
                InventoryLogEntity.REASON_MANUAL_ADJUST,
                null,
                trimOrNull(req.reason()),
                now
        ));
        return toProductDto(product, loadModifiers(product.getId()));
    }

    // ---------- Public Storefront Read ----------

    @Transactional(readOnly = true)
    public CategoryListDto listPublicCategories(String storeId) {
        requireActiveStore(storeId);
        List<CategoryDto> items = categoryRepository.findByStoreIdAndActiveTrueOrderBySortOrderAscNameAsc(storeId)
                .stream().map(this::toCategoryDto).toList();
        return new CategoryListDto(items);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductDto> listPublicProducts(
            String storeId,
            int page,
            int size,
            String categoryId,
            Boolean availableOnly,
            String query
    ) {
        requireActiveStore(storeId);
        String availability = Boolean.TRUE.equals(availableOnly) ? "available" : null;
        return queryProducts(storeId, page, size, categoryId, availability, query, true);
    }

    @Transactional(readOnly = true)
    public ProductDto getPublicProduct(String storeId, String productId) {
        requireActiveStore(storeId);
        ProductEntity product = findProductOr404(productId, storeId);
        if ("hidden".equals(product.getAvailability()) || "archived".equals(product.getAvailability())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "Product not found.");
        }
        return toProductDto(product, loadModifiers(product.getId()));
    }

    // ---------- Internal Atomic InventoryService ----------

    @Override
    @Transactional
    public void reserveStock(String orderId, List<StockItemRequest> items) {
        Instant now = Instant.now();
        for (StockItemRequest item : items) {
            if (item.quantity() <= 0) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "invalid_quantity", "Quantity must be positive.");
            }
            int updated = productRepository.reserveStockAtomic(item.productId(), item.storeId(), item.quantity(), now);
            if (updated == 0) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "insufficient_stock",
                        "Product " + item.productId() + " is unavailable or out of stock."
                );
            }
            ProductEntity product = findProductOr404(item.productId(), item.storeId());
            inventoryLogRepository.save(new InventoryLogEntity(
                    IdGenerator.nextId("inv"),
                    item.productId(),
                    null,
                    -item.quantity(),
                    product.getAvailableStock(),
                    InventoryLogEntity.REASON_ORDER_RESERVE,
                    orderId,
                    "Reserved for order checkout",
                    now
            ));
        }
    }

    @Override
    @Transactional
    public void releaseStock(String orderId, List<StockItemRequest> items) {
        Instant now = Instant.now();
        for (StockItemRequest item : items) {
            if (inventoryLogRepository.existsByProductIdAndReasonAndReferenceId(
                    item.productId(), InventoryLogEntity.REASON_ORDER_RELEASE, orderId)) {
                continue;
            }
            int updated = productRepository.releaseStockAtomic(item.productId(), item.storeId(), item.quantity(), now);
            if (updated > 0) {
                ProductEntity product = findProductOr404(item.productId(), item.storeId());
                inventoryLogRepository.save(new InventoryLogEntity(
                        IdGenerator.nextId("inv"),
                        item.productId(),
                        null,
                        item.quantity(),
                        product.getAvailableStock(),
                        InventoryLogEntity.REASON_ORDER_RELEASE,
                        orderId,
                        "Released expired/cancelled reservation",
                        now
                ));
            }
        }
    }

    @Override
    @Transactional
    public void commitStock(String orderId, List<StockItemRequest> items) {
        Instant now = Instant.now();
        for (StockItemRequest item : items) {
            if (inventoryLogRepository.existsByProductIdAndReasonAndReferenceId(
                    item.productId(), InventoryLogEntity.REASON_ORDER_COMMIT, orderId)) {
                continue;
            }
            int updated = productRepository.commitStockAtomic(item.productId(), item.storeId(), item.quantity(), now);
            if (updated > 0) {
                ProductEntity product = findProductOr404(item.productId(), item.storeId());
                inventoryLogRepository.save(new InventoryLogEntity(
                        IdGenerator.nextId("inv"),
                        item.productId(),
                        null,
                        0,
                        product.getStockQuantity(),
                        InventoryLogEntity.REASON_ORDER_COMMIT,
                        orderId,
                        "Committed reservation on confirmed order",
                        now
                ));
            }
        }
    }

    // ---------- Internal CatalogQueryService ----------

    @Override
    @Transactional(readOnly = true)
    public Optional<ProductDto> findSellableProduct(String storeId, String productId) {
        return productRepository.findByIdAndStoreId(productId, storeId)
                .filter(p -> "available".equals(p.getAvailability()))
                .map(p -> toProductDto(p, loadModifiers(p.getId())));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductGrounding> listVisibleProductsForStore(String storeId) {
        return productRepository.findVisibleForStore(storeId).stream()
                .map(p -> new ProductGrounding(
                        p.getStoreId(),
                        p.getId(),
                        p.getCategoryId(),
                        p.getName(),
                        p.getPublishedDescription(),
                        p.getPriceMinor(),
                        p.getCurrency(),
                        p.getAvailability(),
                        p.getAvailableStock()
                ))
                .toList();
    }

    // ---------- Helpers ----------

    private PageResponse<ProductDto> queryProducts(
            String storeId,
            int page,
            int size,
            String categoryId,
            String availability,
            String query,
            boolean publicOnly
    ) {
        int clampedSize = Math.min(Math.max(size, 1), 100);
        int clampedPage = Math.max(page, 0);
        Specification<ProductEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("storeId"), storeId));
            if (categoryId != null && !categoryId.isBlank()) {
                predicates.add(cb.equal(root.get("categoryId"), categoryId));
            }
            if (availability != null && !availability.isBlank()) {
                predicates.add(cb.equal(root.get("availability"), availability));
            } else if (publicOnly) {
                predicates.add(root.get("availability").in("available", "out_of_stock"));
            } else {
                predicates.add(cb.notEqual(root.get("availability"), "archived"));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(root.get("name")), pattern));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<ProductEntity> result = productRepository.findAll(
                spec,
                PageRequest.of(clampedPage, clampedSize, Sort.by(Sort.Order.asc("sortOrder"), Sort.Order.asc("name")))
        );
        List<ProductDto> items = result.getContent().stream()
                .map(p -> toProductDto(p, loadModifiers(p.getId())))
                .toList();
        return new PageResponse<>(
                items,
                new PageResponse.PageMeta(result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages())
        );
    }

    private void validateModifierGroups(List<ModifierGroupInput> groups) {
        List<FieldErrorItem> errors = new ArrayList<>();
        for (int i = 0; i < groups.size(); i++) {
            ModifierGroupInput g = groups.get(i);
            int min = g.minSelect() != null ? g.minSelect() : (Boolean.TRUE.equals(g.required()) ? 1 : 0);
            int max = g.maxSelect() != null ? g.maxSelect() : 1;
            if ("SINGLE".equals(g.selectionType()) && max > 1) {
                errors.add(new FieldErrorItem("groups[" + i + "].maxSelect", "SINGLE selection groups cannot have maxSelect > 1."));
            }
            if (min > max) {
                errors.add(new FieldErrorItem("groups[" + i + "].minSelect", "minSelect cannot exceed maxSelect."));
            }
            if (min > g.options().size()) {
                errors.add(new FieldErrorItem("groups[" + i + "].minSelect", "minSelect exceeds number of available options."));
            }
            if (Boolean.TRUE.equals(g.required()) && min < 1) {
                errors.add(new FieldErrorItem("groups[" + i + "].minSelect", "Required modifier groups must have minSelect >= 1."));
            }
        }
        if (!errors.isEmpty()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "invalid_modifiers", "Modifier validation failed.", errors);
        }
    }

    private void clearModifiers(String productId) {
        List<ProductModifierGroupEntity> links = productModifierGroupRepository.findByProductIdOrderBySortOrderAsc(productId);
        if (links.isEmpty()) return;
        List<String> groupIds = links.stream().map(ProductModifierGroupEntity::getModifierGroupId).toList();
        productModifierGroupRepository.deleteByProductId(productId);
        modifierOptionRepository.deleteByModifierGroupIdIn(groupIds);
        modifierGroupRepository.deleteAllById(groupIds);
        productModifierGroupRepository.flush();
    }

    private List<ModifierGroupDto> saveModifierGroups(String storeId, String productId, List<ModifierGroupInput> inputs) {
        List<ModifierGroupDto> result = new ArrayList<>();
        for (int i = 0; i < inputs.size(); i++) {
            ModifierGroupInput in = inputs.get(i);
            boolean required = Boolean.TRUE.equals(in.required());
            int min = in.minSelect() != null ? in.minSelect() : (required ? 1 : 0);
            int max = in.maxSelect() != null ? in.maxSelect() : ("SINGLE".equals(in.selectionType()) ? 1 : in.options().size());
            int order = in.sortOrder() != null ? in.sortOrder() : i;

            var group = new ModifierGroupEntity(
                    IdGenerator.nextId("mg"),
                    storeId,
                    in.name().trim(),
                    in.selectionType(),
                    min,
                    max,
                    required,
                    order
            );
            modifierGroupRepository.save(group);
            productModifierGroupRepository.save(new ProductModifierGroupEntity(productId, group.getId(), order));

            List<ModifierOptionDto> optionDtos = new ArrayList<>();
            for (int j = 0; j < in.options().size(); j++) {
                ModifierOptionInput optIn = in.options().get(j);
                var opt = new ModifierOptionEntity(
                        IdGenerator.nextId("mo"),
                        group.getId(),
                        optIn.name().trim(),
                        optIn.priceDeltaMinor() != null ? optIn.priceDeltaMinor() : 0L,
                        optIn.available() == null || optIn.available(),
                        Boolean.TRUE.equals(optIn.isDefault()),
                        optIn.sortOrder() != null ? optIn.sortOrder() : j
                );
                modifierOptionRepository.save(opt);
                optionDtos.add(toOptionDto(opt));
            }
            result.add(new ModifierGroupDto(
                    group.getId(), group.getName(), group.getSelectionType(),
                    group.isRequired(), group.getMinSelect(), group.getMaxSelect(),
                    group.getSortOrder(), optionDtos
            ));
        }
        return result;
    }

    private List<ModifierGroupDto> loadModifiers(String productId) {
        List<ProductModifierGroupEntity> links = productModifierGroupRepository.findByProductIdOrderBySortOrderAsc(productId);
        if (links.isEmpty()) return List.of();
        List<String> groupIds = links.stream().map(ProductModifierGroupEntity::getModifierGroupId).toList();
        Map<String, ModifierGroupEntity> groups = modifierGroupRepository.findByIdInOrderBySortOrderAsc(groupIds).stream()
                .collect(Collectors.toMap(ModifierGroupEntity::getId, g -> g));
        Map<String, List<ModifierOptionEntity>> optionsByGroup = modifierOptionRepository
                .findByModifierGroupIdInOrderBySortOrderAsc(groupIds).stream()
                .collect(Collectors.groupingBy(ModifierOptionEntity::getModifierGroupId));

        return links.stream()
                .map(link -> groups.get(link.getModifierGroupId()))
                .filter(g -> g != null)
                .sorted(Comparator.comparingInt(ModifierGroupEntity::getSortOrder))
                .map(g -> new ModifierGroupDto(
                        g.getId(),
                        g.getName(),
                        g.getSelectionType(),
                        g.isRequired(),
                        g.getMinSelect(),
                        g.getMaxSelect(),
                        g.getSortOrder(),
                        optionsByGroup.getOrDefault(g.getId(), List.of()).stream().map(this::toOptionDto).toList()
                ))
                .toList();
    }

    private void requireStoreAccess(String userId, String storeId) {
        if (!storeQueryService.hasActiveStoreAccess(userId, storeId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "Store not found.");
        }
    }

    private void requireActiveStore(String storeId) {
        if (!storeQueryService.isActiveStore(storeId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "Store not found.");
        }
    }

    private CategoryEntity findCategoryOr404(String categoryId, String storeId) {
        return categoryRepository.findByIdAndStoreId(categoryId, storeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "Category not found."));
    }

    private ProductEntity findProductOr404(String productId, String storeId) {
        return productRepository.findByIdAndStoreId(productId, storeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "Product not found."));
    }

    private CategoryDto toCategoryDto(CategoryEntity c) {
        return new CategoryDto(c.getId(), c.getStoreId(), c.getName(), c.getDescription(), c.getSortOrder(), c.isActive(), c.getCreatedAt());
    }

    private ModifierOptionDto toOptionDto(ModifierOptionEntity o) {
        return new ModifierOptionDto(o.getId(), o.getName(), o.getPriceDeltaMinor(), o.isAvailable(), o.isDefault(), o.getSortOrder());
    }

    private ProductDto toProductDto(ProductEntity p, List<ModifierGroupDto> modifiers) {
        return new ProductDto(
                p.getId(),
                p.getStoreId(),
                p.getCategoryId(),
                p.getName(),
                p.getPublishedDescription(),
                p.getImageUrl(),
                p.getPriceMinor(),
                p.getCurrency(),
                p.getStockQuantity(),
                p.getReservedQuantity(),
                p.getAvailableStock(),
                p.getLowStockThreshold(),
                p.isAllowNote(),
                p.getAvailability(),
                p.getSortOrder(),
                modifiers,
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
