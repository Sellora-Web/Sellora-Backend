package com.sellora.modules.store.api;

import com.sellora.common.PageResponse;
import com.sellora.common.SecurityUtils;
import com.sellora.modules.store.dto.StoreDtos.ReplaceOpeningHoursRequest;
import com.sellora.modules.store.dto.StoreDtos.StoreDto;
import com.sellora.modules.store.dto.StoreDtos.StoreOpeningHoursDto;
import com.sellora.modules.store.dto.StoreDtos.UpdateStoreRequest;
import com.sellora.modules.store.service.StoreService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Seller endpoints scoped strictly to stores/branches assigned via active store_members rows.
 */
@RestController
@RequestMapping("/api/v1/seller/stores")
public class SellerStoreController {

    private final StoreService storeOps;

    public SellerStoreController(StoreService storeOps) {
        this.storeOps = storeOps;
    }

    @GetMapping
    public PageResponse<StoreDto> myAssignedBranches() {
        return storeOps.listSellerStores(SecurityUtils.currentUserId());
    }

    @GetMapping("/{storeId}")
    public StoreDto branchDetails(@PathVariable String storeId) {
        return storeOps.getSellerStore(SecurityUtils.currentUserId(), storeId);
    }

    @PatchMapping("/{storeId}")
    public StoreDto editBranchSettings(
            @PathVariable String storeId,
            @Valid @RequestBody UpdateStoreRequest payload
    ) {
        return storeOps.updateSellerStore(SecurityUtils.currentUserId(), storeId, payload);
    }

    @PutMapping("/{storeId}/opening-hours")
    public StoreOpeningHoursDto saveWeeklySchedule(
            @PathVariable String storeId,
            @Valid @RequestBody ReplaceOpeningHoursRequest payload
    ) {
        return storeOps.replaceOpeningHours(SecurityUtils.currentUserId(), storeId, payload);
    }
}
