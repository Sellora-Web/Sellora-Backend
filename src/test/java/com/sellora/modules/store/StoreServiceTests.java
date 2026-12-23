package com.sellora.modules.store;

import com.sellora.common.ApiException;
import com.sellora.modules.store.domain.StoreEntity;
import com.sellora.modules.store.domain.StoreOpeningHourEntity;
import com.sellora.modules.store.dto.StoreDtos.AssignStoreMemberRequest;
import com.sellora.modules.store.dto.StoreDtos.CreateStoreRequest;
import com.sellora.modules.store.dto.StoreDtos.OpeningHourSlotDto;
import com.sellora.modules.store.dto.StoreDtos.ReplaceOpeningHoursRequest;
import com.sellora.modules.store.repository.StoreMemberRepository;
import com.sellora.modules.store.repository.StoreOpeningHourRepository;
import com.sellora.modules.store.repository.StoreRepository;
import com.sellora.modules.store.service.StoreService;
import com.sellora.modules.user.service.IdentityQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StoreServiceTests {

    @Mock StoreRepository storeRepository;
    @Mock StoreMemberRepository storeMemberRepository;
    @Mock StoreOpeningHourRepository openingHourRepository;
    @Mock IdentityQueryService identityQueryService;

    private Clock fixedClock;
    private StoreService storeService;

    @BeforeEach
    void setUp() {
        // 2026-04-15 03:00 UTC == 10:00 ICT (Wednesday, dayOfWeek = 3)
        fixedClock = Clock.fixed(Instant.parse("2026-04-15T03:00:00Z"), ZoneOffset.UTC);
        storeService = new StoreService(
                storeRepository, storeMemberRepository, openingHourRepository, identityQueryService, fixedClock
        );
    }

    @Test
    void adminCreateStoreStartsActiveWithUniqueSlug() {
        when(storeRepository.existsBySlug("bun-bo-co-ba")).thenReturn(true);
        when(storeRepository.existsBySlug("bun-bo-co-ba-2")).thenReturn(false);
        when(storeRepository.save(any(StoreEntity.class))).thenAnswer(inv -> inv.getArgument(0));

        var dto = storeService.adminCreateStore(new CreateStoreRequest(
                "Bún Bò Cô Ba", "Delicious", "Cancel before prep", null, null,
                "0909888777", "45 Le Loi, Q1", 10.7745, 106.7012,
                new BigDecimal("5.00"), 15000L, 5000L, 30000L, "VND", "SELF_DELIVERY", "Asia/Ho_Chi_Minh"
        ));

        assertEquals("active", dto.status());
        assertEquals("bun-bo-co-ba-2", dto.slug());
        assertEquals("VND", dto.currency());
    }

    @Test
    void sellerWithoutMembershipGets404() {
        when(storeMemberRepository.existsByStoreIdAndUserIdAndStatus("str-9", "usr-1", "active")).thenReturn(false);

        var ex = assertThrows(ApiException.class, () -> storeService.getSellerStore("usr-1", "str-9"));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void replaceOpeningHoursRejectsReversedTimeRangeWith422() {
        var store = new StoreEntity("str-1", "Shop", "shop", null, null, null, null,
                "0901234567", "Addr", 10.77, 106.70, new BigDecimal("5.0"),
                15000, 5000, 30000, "VND", "SELF_DELIVERY", "Asia/Ho_Chi_Minh", fixedClock.instant());
        when(storeMemberRepository.existsByStoreIdAndUserIdAndStatus("str-1", "usr-1", "active")).thenReturn(true);
        when(storeRepository.findById("str-1")).thenReturn(Optional.of(store));

        var ex = assertThrows(ApiException.class, () -> storeService.replaceOpeningHours(
                "usr-1", "str-1",
                new ReplaceOpeningHoursRequest("Asia/Ho_Chi_Minh", List.of(new OpeningHourSlotDto(3, "21:00", "08:00", false)))
        ));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, ex.getStatus());
        assertTrue(!ex.getFieldErrors().isEmpty());
    }

    @Test
    void listPublicStoresFiltersByRadiusAndSortsNearestFirst() {
        var near = new StoreEntity("str-near", "Near Shop", "near", null, null, null, null,
                "0901111111", "Q1", 10.7730, 106.7000, new BigDecimal("5.0"),
                15000, 5000, 30000, "VND", "SELF_DELIVERY", "Asia/Ho_Chi_Minh", fixedClock.instant());
        var mid = new StoreEntity("str-mid", "Mid Shop", "mid", null, null, null, null,
                "0902222222", "Binh Thanh", 10.7900, 106.7100, new BigDecimal("5.0"),
                15000, 5000, 30000, "VND", "SELF_DELIVERY", "Asia/Ho_Chi_Minh", fixedClock.instant());
        var far = new StoreEntity("str-far", "Far Shop", "far", null, null, null, null,
                "0903333333", "Thu Duc", 10.8500, 106.7700, new BigDecimal("5.0"),
                15000, 5000, 30000, "VND", "SELF_DELIVERY", "Asia/Ho_Chi_Minh", fixedClock.instant());

        when(storeRepository.findByStatusOrderByCreatedAtDesc("active")).thenReturn(List.of(far, mid, near));
        var openSlot = new StoreOpeningHourEntity("soh", "str", (short) 3, LocalTime.of(7, 0), LocalTime.of(22, 0), false);
        when(openingHourRepository.findByStoreIdOrderByDayOfWeekAscOpenTimeAsc(any())).thenReturn(List.of(openSlot));

        var res = storeService.listPublicStores(0, 20, 10.7725, 106.6980, 4.0, null, true);

        assertEquals(2, res.items().size());
        assertEquals("str-near", res.items().get(0).storeId());
        assertEquals("str-mid", res.items().get(1).storeId());
        assertTrue(res.items().get(0).distanceKm() < res.items().get(1).distanceKm());
    }

    @Test
    void adminAssignStoreMemberValidatesUserExists() {
        var store = new StoreEntity("str-1", "Shop", "shop", null, null, null, null,
                "0901234567", "Addr", 10.77, 106.70, new BigDecimal("5.0"),
                15000, 5000, 30000, "VND", "SELF_DELIVERY", "Asia/Ho_Chi_Minh", fixedClock.instant());
        when(storeRepository.findById("str-1")).thenReturn(Optional.of(store));
        when(identityQueryService.findPrincipal("usr-missing")).thenReturn(Optional.empty());

        var ex = assertThrows(ApiException.class, () -> storeService.adminAssignStoreMember(
                "str-1", new AssignStoreMemberRequest("usr-missing", "MANAGER", "active")
        ));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }
}
