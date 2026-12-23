package com.sellora.modules.store.service;

import com.sellora.common.ApiException;
import com.sellora.common.ErrorResponse.FieldErrorItem;
import com.sellora.common.GeoUtils;
import com.sellora.common.IdGenerator;
import com.sellora.common.PageResponse;
import com.sellora.modules.store.domain.StoreEntity;
import com.sellora.modules.store.domain.StoreMemberEntity;
import com.sellora.modules.store.domain.StoreOpeningHourEntity;
import com.sellora.modules.store.dto.StoreDtos.AssignStoreMemberRequest;
import com.sellora.modules.store.dto.StoreDtos.CreateStoreRequest;
import com.sellora.modules.store.dto.StoreDtos.OpeningHourSlotDto;
import com.sellora.modules.store.dto.StoreDtos.ReplaceOpeningHoursRequest;
import com.sellora.modules.store.dto.StoreDtos.StoreDto;
import com.sellora.modules.store.dto.StoreDtos.StoreOpeningHoursDto;
import com.sellora.modules.store.dto.StoreDtos.UpdateStoreRequest;
import com.sellora.modules.store.dto.StoreDtos.UpdateStoreStatusRequest;
import com.sellora.modules.store.repository.StoreMemberRepository;
import com.sellora.modules.store.repository.StoreOpeningHourRepository;
import com.sellora.modules.store.repository.StoreRepository;
import com.sellora.modules.user.dto.UserDtos.StoreMembershipDto;
import com.sellora.modules.user.service.IdentityQueryService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class StoreService implements StoreQueryService {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");
    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");
    private static final String DEFAULT_TIMEZONE = "Asia/Ho_Chi_Minh";

    private final StoreRepository storeRepository;
    private final StoreMemberRepository storeMemberRepository;
    private final StoreOpeningHourRepository openingHourRepository;
    private final IdentityQueryService identityQueryService;
    private final Clock clock;

    @Autowired
    public StoreService(
            StoreRepository storeRepository,
            StoreMemberRepository storeMemberRepository,
            StoreOpeningHourRepository openingHourRepository,
            IdentityQueryService identityQueryService
    ) {
        this(storeRepository, storeMemberRepository, openingHourRepository, identityQueryService, Clock.systemUTC());
    }

    public StoreService(
            StoreRepository storeRepository,
            StoreMemberRepository storeMemberRepository,
            StoreOpeningHourRepository openingHourRepository,
            IdentityQueryService identityQueryService,
            Clock clock
    ) {
        this.storeRepository = storeRepository;
        this.storeMemberRepository = storeMemberRepository;
        this.openingHourRepository = openingHourRepository;
        this.identityQueryService = identityQueryService;
        this.clock = clock;
    }

    @Transactional
    public StoreDto adminCreateStore(CreateStoreRequest req) {
        String tz = req.timezone() != null && !req.timezone().isBlank() ? req.timezone().trim() : DEFAULT_TIMEZONE;
        validateTimezone(tz);

        Instant now = Instant.now(clock);
        String slug = buildUniqueSlug(req.name());
        var store = new StoreEntity(
                IdGenerator.nextId("str"),
                req.name().trim(),
                slug,
                trimOrNull(req.description()),
                trimOrNull(req.publicPolicy()),
                trimOrNull(req.logoUrl()),
                trimOrNull(req.bannerUrl()),
                req.phone().trim(),
                req.addressLine().trim(),
                req.latitude(),
                req.longitude(),
                req.maxDeliveryRadiusKm(),
                req.baseDeliveryFeeMinor(),
                req.perKmFeeMinor(),
                req.minOrderAmountMinor(),
                req.currency() != null ? req.currency() : "VND",
                req.deliveryMode() != null ? req.deliveryMode() : "SELF_DELIVERY",
                tz,
                now
        );
        storeRepository.save(store);
        return toStoreDto(store, List.of(), null);
    }

    @Transactional(readOnly = true)
    public PageResponse<StoreDto> adminListStores(int page, int size, String status, String query) {
        int clampedSize = Math.min(Math.max(size, 1), 100);
        int clampedPage = Math.max(page, 0);
        Specification<StoreEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), pattern),
                        cb.like(cb.lower(root.get("addressLine")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<StoreEntity> result = storeRepository.findAll(
                spec,
                PageRequest.of(clampedPage, clampedSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        List<StoreDto> items = result.getContent().stream().map(this::loadAndMap).toList();
        return new PageResponse<>(
                items,
                new PageResponse.PageMeta(result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages())
        );
    }

    @Transactional(readOnly = true)
    public StoreDto adminGetStore(String storeId) {
        return loadAndMap(findStoreOr404(storeId));
    }

    @Transactional
    public StoreDto adminUpdateStoreStatus(String storeId, UpdateStoreStatusRequest req) {
        StoreEntity store = findStoreOr404(storeId);
        store.updateStatus(req.status(), trimOrNull(req.reason()), Instant.now(clock));
        return loadAndMap(store);
    }

    @Transactional
    public StoreMembershipDto adminAssignStoreMember(String storeId, AssignStoreMemberRequest req) {
        StoreEntity store = findStoreOr404(storeId);
        if (identityQueryService.findPrincipal(req.userId()).isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "User not found.");
        }
        String status = req.status() != null ? req.status() : "active";
        StoreMemberEntity member = storeMemberRepository.findByStoreIdAndUserId(storeId, req.userId())
                .map(existing -> {
                    existing.update(req.memberRole(), status);
                    return existing;
                })
                .orElseGet(() -> storeMemberRepository.save(new StoreMemberEntity(
                        storeId,
                        req.userId(),
                        req.memberRole(),
                        status,
                        Instant.now(clock)
                )));
        return new StoreMembershipDto(store.getId(), store.getName(), member.getMemberRole(), member.getStatus());
    }

    @Transactional(readOnly = true)
    public PageResponse<StoreDto> listSellerStores(String userId) {
        List<String> storeIds = storeMemberRepository.findByUserIdAndStatus(userId, "active").stream()
                .map(StoreMemberEntity::getStoreId)
                .toList();
        if (storeIds.isEmpty()) {
            return new PageResponse<>(List.of(), new PageResponse.PageMeta(0, 20, 0, 0));
        }
        List<StoreDto> items = storeRepository.findAllById(storeIds).stream()
                .sorted(Comparator.comparing(StoreEntity::getCreatedAt).reversed())
                .map(this::loadAndMap)
                .toList();
        return new PageResponse<>(items, new PageResponse.PageMeta(0, Math.max(items.size(), 20), items.size(), 1));
    }

    @Transactional(readOnly = true)
    public StoreDto getSellerStore(String userId, String storeId) {
        StoreEntity store = requireSellerStoreAccess(userId, storeId);
        return loadAndMap(store);
    }

    @Transactional
    public StoreDto updateSellerStore(String userId, String storeId, UpdateStoreRequest req) {
        StoreEntity store = requireSellerStoreAccess(userId, storeId);
        store.updateDetails(
                trimOrNull(req.name()),
                trimOrNull(req.description()),
                trimOrNull(req.publicPolicy()),
                trimOrNull(req.logoUrl()),
                trimOrNull(req.bannerUrl()),
                trimOrNull(req.phone()),
                trimOrNull(req.addressLine()),
                req.latitude(),
                req.longitude(),
                req.maxDeliveryRadiusKm(),
                req.baseDeliveryFeeMinor(),
                req.perKmFeeMinor(),
                req.minOrderAmountMinor(),
                req.deliveryMode(),
                req.temporarilyClosed(),
                Instant.now(clock)
        );
        return loadAndMap(store);
    }

    @Transactional
    public StoreOpeningHoursDto replaceOpeningHours(String userId, String storeId, ReplaceOpeningHoursRequest req) {
        StoreEntity store = requireSellerStoreAccess(userId, storeId);
        String timezone = req.timezone() != null && !req.timezone().isBlank() ? req.timezone().trim() : store.getTimezone();
        validateTimezone(timezone);

        List<StoreOpeningHourEntity> entities = validateAndConvertSlots(storeId, req.slots());
        openingHourRepository.deleteByStoreId(storeId);
        openingHourRepository.flush();
        openingHourRepository.saveAll(entities);
        store.setTimezone(timezone, Instant.now(clock));

        boolean isOpenNow = OpeningHoursEvaluator.isOpenNow(store, entities, clock);
        return new StoreOpeningHoursDto(
                store.getId(),
                store.getTimezone(),
                isOpenNow,
                store.isTemporarilyClosed(),
                entities.stream().map(this::toSlotDto).toList()
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<StoreDto> listPublicStores(
            int page,
            int size,
            Double lat,
            Double lng,
            Double radiusKm,
            String query,
            Boolean openNow
    ) {
        if ((lat == null) != (lng == null)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "invalid_coordinates",
                    "Both lat and lng must be provided together.",
                    List.of(new FieldErrorItem("lat/lng", "Provide both coordinates or omit both."))
            );
        }
        int clampedSize = Math.min(Math.max(size, 1), 100);
        int clampedPage = Math.max(page, 0);
        String normalizedQ = query != null && !query.isBlank() ? query.trim().toLowerCase(Locale.ROOT) : null;

        List<StoreDto> filtered = new ArrayList<>();
        for (StoreEntity store : storeRepository.findByStatusOrderByCreatedAtDesc("active")) {
            if (normalizedQ != null) {
                boolean matches = store.getName().toLowerCase(Locale.ROOT).contains(normalizedQ)
                        || store.getAddressLine().toLowerCase(Locale.ROOT).contains(normalizedQ);
                if (!matches) continue;
            }

            Double distanceKm = null;
            if (lat != null && lng != null) {
                distanceKm = GeoUtils.distanceKm(lat, lng, store.getLatitude(), store.getLongitude());
                double maxAllowed = store.getMaxDeliveryRadiusKm().doubleValue();
                double effectiveLimit = radiusKm != null ? Math.min(radiusKm, maxAllowed) : maxAllowed;
                if (distanceKm > effectiveLimit) {
                    continue;
                }
            }

            List<StoreOpeningHourEntity> slots = openingHourRepository.findByStoreIdOrderByDayOfWeekAscOpenTimeAsc(store.getId());
            StoreDto dto = toStoreDto(store, slots, distanceKm);
            if (Boolean.TRUE.equals(openNow) && !dto.isOpenNow()) {
                continue;
            }
            if (Boolean.FALSE.equals(openNow) && dto.isOpenNow()) {
                continue;
            }
            filtered.add(dto);
        }

        if (lat != null) {
            filtered.sort(Comparator.comparingDouble(StoreDto::distanceKm));
        }

        long total = filtered.size();
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / clampedSize);
        int fromIdx = Math.min(clampedPage * clampedSize, filtered.size());
        int toIdx = Math.min(fromIdx + clampedSize, filtered.size());
        List<StoreDto> pageItems = filtered.subList(fromIdx, toIdx);

        return new PageResponse<>(
                pageItems,
                new PageResponse.PageMeta(clampedPage, clampedSize, total, totalPages)
        );
    }

    @Transactional(readOnly = true)
    public StoreDto getPublicStore(String storeId) {
        StoreEntity store = storeRepository.findByIdAndStatus(storeId, "active")
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "Store not found."));
        return loadAndMap(store);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<StoreSnapshot> findStore(String storeId) {
        return storeRepository.findById(storeId).map(store -> {
            List<StoreOpeningHourEntity> slots = openingHourRepository.findByStoreIdOrderByDayOfWeekAscOpenTimeAsc(store.getId());
            return new StoreSnapshot(
                    store.getId(),
                    store.getName(),
                    store.getStatus(),
                    OpeningHoursEvaluator.isOpenNow(store, slots, clock),
                    store.getLatitude(),
                    store.getLongitude(),
                    store.getMaxDeliveryRadiusKm(),
                    store.getBaseDeliveryFeeMinor(),
                    store.getPerKmFeeMinor(),
                    store.getMinOrderAmountMinor(),
                    store.getCurrency(),
                    store.getDeliveryMode(),
                    store.getPublicPolicy()
            );
        });
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isActiveStore(String storeId) {
        return storeRepository.findByIdAndStatus(storeId, "active").isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasActiveStoreAccess(String userId, String storeId) {
        return storeMemberRepository.existsByStoreIdAndUserIdAndStatus(storeId, userId, "active");
    }

    private StoreEntity requireSellerStoreAccess(String userId, String storeId) {
        if (!storeMemberRepository.existsByStoreIdAndUserIdAndStatus(storeId, userId, "active")) {
            throw new ApiException(HttpStatus.NOT_FOUND, "not_found", "Store not found.");
        }
        return findStoreOr404(storeId);
    }

    private StoreEntity findStoreOr404(String storeId) {
        return storeRepository.findById(storeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "Store not found."));
    }

    private StoreDto loadAndMap(StoreEntity store) {
        List<StoreOpeningHourEntity> slots = openingHourRepository.findByStoreIdOrderByDayOfWeekAscOpenTimeAsc(store.getId());
        return toStoreDto(store, slots, null);
    }

    private StoreDto toStoreDto(StoreEntity s, List<StoreOpeningHourEntity> slots, Double distanceKm) {
        boolean isOpenNow = OpeningHoursEvaluator.isOpenNow(s, slots, clock);
        return new StoreDto(
                s.getId(),
                s.getName(),
                s.getSlug(),
                s.getDescription(),
                s.getPublicPolicy(),
                s.getLogoUrl(),
                s.getBannerUrl(),
                s.getPhone(),
                s.getAddressLine(),
                s.getLatitude(),
                s.getLongitude(),
                distanceKm,
                s.getMaxDeliveryRadiusKm(),
                s.getBaseDeliveryFeeMinor(),
                s.getPerKmFeeMinor(),
                s.getMinOrderAmountMinor(),
                s.getCurrency(),
                s.getDeliveryMode(),
                s.getTimezone(),
                s.isTemporarilyClosed(),
                isOpenNow,
                slots.stream().map(this::toSlotDto).toList(),
                s.getStatus(),
                s.getStatusReason(),
                s.getCreatedAt(),
                s.getUpdatedAt()
        );
    }

    private OpeningHourSlotDto toSlotDto(StoreOpeningHourEntity e) {
        return new OpeningHourSlotDto(
                e.getDayOfWeek(),
                e.getOpenTime() != null ? e.getOpenTime().format(HH_MM) : null,
                e.getCloseTime() != null ? e.getCloseTime().format(HH_MM) : null,
                e.isClosed()
        );
    }

    private List<StoreOpeningHourEntity> validateAndConvertSlots(String storeId, List<OpeningHourSlotDto> slots) {
        List<FieldErrorItem> errors = new ArrayList<>();
        List<StoreOpeningHourEntity> result = new ArrayList<>();
        for (int i = 0; i < slots.size(); i++) {
            OpeningHourSlotDto slot = slots.get(i);
            if (slot.closed()) {
                result.add(new StoreOpeningHourEntity(IdGenerator.nextId("soh"), storeId, (short) slot.dayOfWeek(), null, null, true));
                continue;
            }
            if (slot.openTime() == null || slot.closeTime() == null) {
                errors.add(new FieldErrorItem("slots[" + i + "]", "openTime and closeTime are required when closed is false."));
                continue;
            }
            LocalTime open = LocalTime.parse(slot.openTime(), HH_MM);
            LocalTime close = LocalTime.parse(slot.closeTime(), HH_MM);
            if (!open.isBefore(close)) {
                errors.add(new FieldErrorItem("slots[" + i + "].closeTime", "closeTime must be after openTime."));
                continue;
            }
            result.add(new StoreOpeningHourEntity(IdGenerator.nextId("soh"), storeId, (short) slot.dayOfWeek(), open, close, false));
        }
        if (!errors.isEmpty()) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "invalid_opening_hours", "Opening hours validation failed.", errors);
        }
        result.sort(Comparator.comparingInt(StoreOpeningHourEntity::getDayOfWeek)
                .thenComparing(StoreOpeningHourEntity::getOpenTime, Comparator.nullsFirst(Comparator.naturalOrder())));
        return result;
    }

    private void validateTimezone(String timezone) {
        try {
            ZoneId.of(timezone);
        } catch (DateTimeException ex) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "invalid_timezone",
                    "Invalid IANA timezone identifier.",
                    List.of(new FieldErrorItem("timezone", "Unknown timezone: " + timezone))
            );
        }
    }

    private String buildUniqueSlug(String name) {
        String normalized = Normalizer.normalize(name.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        String base = NON_ALNUM.matcher(normalized).replaceAll("-").replaceAll("^-|-$", "");
        if (base.isEmpty()) base = "store";
        String candidate = base;
        int counter = 2;
        while (storeRepository.existsBySlug(candidate)) {
            candidate = base + "-" + counter++;
        }
        return candidate;
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
