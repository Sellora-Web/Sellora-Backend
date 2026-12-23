package com.sellora.modules.store.api;

import com.sellora.common.PageResponse;
import com.sellora.modules.store.dto.StoreDtos.StoreDto;
import com.sellora.modules.store.service.StoreService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public discovery endpoints for active stores/branches with Haversine radius filtering.
 */
@RestController
@RequestMapping("/api/v1/public/stores")
public class PublicStoreController {

    private final StoreService storeOps;

    public PublicStoreController(StoreService storeOps) {
        this.storeOps = storeOps;
    }

    @GetMapping
    public PageResponse<StoreDto> discoverStores(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Double lat,
            @RequestParam(required = false) Double lng,
            @RequestParam(required = false) Double radiusKm,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean openNow
    ) {
        return storeOps.listPublicStores(page, size, lat, lng, radiusKm, q, openNow);
    }

    @GetMapping("/{storeId}")
    public StoreDto viewStoreProfile(@PathVariable String storeId) {
        return storeOps.getPublicStore(storeId);
    }
}
