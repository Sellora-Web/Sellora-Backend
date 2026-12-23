package com.sellora.modules.store.repository;

import com.sellora.modules.store.domain.StoreOpeningHourEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StoreOpeningHourRepository extends JpaRepository<StoreOpeningHourEntity, String> {

    List<StoreOpeningHourEntity> findByStoreIdOrderByDayOfWeekAscOpenTimeAsc(String storeId);

    void deleteByStoreId(String storeId);
}
