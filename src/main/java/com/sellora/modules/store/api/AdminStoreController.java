package com.sellora.modules.store.api;

import com.sellora.common.PageResponse;
import com.sellora.modules.store.dto.StoreDtos.AssignStoreMemberRequest;
import com.sellora.modules.store.dto.StoreDtos.CreateStoreRequest;
import com.sellora.modules.store.dto.StoreDtos.StoreDto;
import com.sellora.modules.store.dto.StoreDtos.UpdateStoreStatusRequest;
import com.sellora.modules.store.service.StoreService;
import com.sellora.modules.user.dto.UserDtos.StoreMembershipDto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Admin endpoints for provisioning stores/branches and assigning staff memberships (B2B model).
 */
@RestController
@RequestMapping("/api/v1/admin/stores")
public class AdminStoreController {

    private final StoreService storeOps;

    public AdminStoreController(StoreService storeOps) {
        this.storeOps = storeOps;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StoreDto provisionBranch(@Valid @RequestBody CreateStoreRequest payload) {
        return storeOps.adminCreateStore(payload);
    }

    @GetMapping
    public PageResponse<StoreDto> browseBranches(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String q
    ) {
        return storeOps.adminListStores(page, size, status, q);
    }

    @GetMapping("/{storeId}")
    public StoreDto fetchBranch(@PathVariable String storeId) {
        return storeOps.adminGetStore(storeId);
    }

    @PatchMapping("/{storeId}/status")
    public StoreDto switchBranchStatus(
            @PathVariable String storeId,
            @Valid @RequestBody UpdateStoreStatusRequest payload
    ) {
        return storeOps.adminUpdateStoreStatus(storeId, payload);
    }

    @PutMapping("/{storeId}/members")
    public StoreMembershipDto assignStaffMember(
            @PathVariable String storeId,
            @Valid @RequestBody AssignStoreMemberRequest payload
    ) {
        return storeOps.adminAssignStoreMember(storeId, payload);
    }
}
