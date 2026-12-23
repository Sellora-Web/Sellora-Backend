package com.sellora.modules.store.service;

import com.sellora.modules.store.domain.StoreEntity;
import com.sellora.modules.store.domain.StoreOpeningHourEntity;

import java.time.Clock;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * Evaluates whether a store is currently accepting orders using the store's own timezone.
 */
public final class OpeningHoursEvaluator {
    private OpeningHoursEvaluator() {
    }

    public static boolean isOpenNow(StoreEntity store, List<StoreOpeningHourEntity> slots, Clock clock) {
        if (!"active".equals(store.getStatus()) || store.isTemporarilyClosed()) {
            return false;
        }
        if (slots == null || slots.isEmpty()) {
            return false;
        }
        ZoneId zone = ZoneId.of(store.getTimezone());
        ZonedDateTime localNow = ZonedDateTime.now(clock).withZoneSameInstant(zone);
        short dayOfWeek = (short) localNow.getDayOfWeek().getValue(); // 1=Mon .. 7=Sun
        LocalTime timeNow = localNow.toLocalTime();

        return slots.stream().anyMatch(slot ->
                !slot.isClosed()
                        && slot.getDayOfWeek() == dayOfWeek
                        && slot.getOpenTime() != null
                        && slot.getCloseTime() != null
                        && !timeNow.isBefore(slot.getOpenTime())
                        && timeNow.isBefore(slot.getCloseTime())
        );
    }
}
