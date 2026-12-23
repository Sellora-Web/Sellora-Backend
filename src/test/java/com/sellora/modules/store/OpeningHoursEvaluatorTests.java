package com.sellora.modules.store;

import com.sellora.modules.store.domain.StoreEntity;
import com.sellora.modules.store.domain.StoreOpeningHourEntity;
import com.sellora.modules.store.service.OpeningHoursEvaluator;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpeningHoursEvaluatorTests {

    private StoreEntity activeStore(String tz) {
        return new StoreEntity(
                "str-1", "Bun Bo Co Ba", "bun-bo-co-ba", null, null, null, null,
                "0909888777", "45 Le Loi, Q1", 10.7745, 106.7012,
                new BigDecimal("5.00"), 15000, 5000, 30000,
                "VND", "SELF_DELIVERY", tz, Instant.parse("2026-04-15T00:00:00Z")
        );
    }

    @Test
    void respectsStoreTimezoneRatherThanUtc() {
        // 2026-04-15 is Wednesday (ISO 3). 01:00 UTC == 08:00 Asia/Ho_Chi_Minh (+07:00)
        Clock fixedUtc = Clock.fixed(Instant.parse("2026-04-15T01:00:00Z"), ZoneOffset.UTC);
        var store = activeStore("Asia/Ho_Chi_Minh");
        var slot = new StoreOpeningHourEntity("soh-1", "str-1", (short) 3, LocalTime.of(7, 0), LocalTime.of(21, 0), false);

        assertTrue(OpeningHoursEvaluator.isOpenNow(store, List.of(slot), fixedUtc));
    }

    @Test
    void returnsFalseAtExactClosingTimeAndWhenTemporarilyClosed() {
        // 14:00 UTC == 21:00 ICT (exclusive end)
        Clock atClose = Clock.fixed(Instant.parse("2026-04-15T14:00:00Z"), ZoneOffset.UTC);
        var store = activeStore("Asia/Ho_Chi_Minh");
        var slot = new StoreOpeningHourEntity("soh-1", "str-1", (short) 3, LocalTime.of(7, 0), LocalTime.of(21, 0), false);

        assertFalse(OpeningHoursEvaluator.isOpenNow(store, List.of(slot), atClose));

        Clock midday = Clock.fixed(Instant.parse("2026-04-15T05:00:00Z"), ZoneOffset.UTC);
        store.updateDetails(null, null, null, null, null, null, null, null, null, null, null, null, null, null, true, midday.instant());
        assertFalse(OpeningHoursEvaluator.isOpenNow(store, List.of(slot), midday));
    }

    @Test
    void returnsFalseWhenStoreIsSuspendedOrDayIsClosed() {
        Clock midday = Clock.fixed(Instant.parse("2026-04-15T05:00:00Z"), ZoneOffset.UTC);
        var store = activeStore("Asia/Ho_Chi_Minh");
        var closedSlot = new StoreOpeningHourEntity("soh-1", "str-1", (short) 3, null, null, true);
        assertFalse(OpeningHoursEvaluator.isOpenNow(store, List.of(closedSlot), midday));

        var openSlot = new StoreOpeningHourEntity("soh-2", "str-1", (short) 3, LocalTime.of(7, 0), LocalTime.of(21, 0), false);
        store.updateStatus("suspended", "Renovation", midday.instant());
        assertFalse(OpeningHoursEvaluator.isOpenNow(store, List.of(openSlot), midday));
    }

    @Test
    void supportsMultipleShiftsPerDay() {
        var store = activeStore("Asia/Ho_Chi_Minh");
        var lunch = new StoreOpeningHourEntity("soh-1", "str-1", (short) 3, LocalTime.of(10, 0), LocalTime.of(14, 0), false);
        var dinner = new StoreOpeningHourEntity("soh-2", "str-1", (short) 3, LocalTime.of(17, 0), LocalTime.of(22, 0), false);

        // 08:00 UTC == 15:00 ICT (between shifts)
        Clock breakTime = Clock.fixed(Instant.parse("2026-04-15T08:00:00Z"), ZoneOffset.UTC);
        assertFalse(OpeningHoursEvaluator.isOpenNow(store, List.of(lunch, dinner), breakTime));

        // 11:30 UTC == 18:30 ICT (dinner shift)
        Clock dinnerTime = Clock.fixed(Instant.parse("2026-04-15T11:30:00Z"), ZoneOffset.UTC);
        assertTrue(OpeningHoursEvaluator.isOpenNow(store, List.of(lunch, dinner), dinnerTime));
    }
}
