package com.sellora.modules.user.service;

import com.sellora.modules.user.dto.UserDtos.StoreMembershipDto;

import java.util.List;
import java.util.Optional;

/**
 * Public read-only contract exposed to Member 2 (order/cart) and Member 3 (payment/notification/chatbot).
 */
public interface IdentityQueryService {

    record PrincipalSummary(
            String userId,
            String email,
            boolean emailVerified,
            List<String> activeRoles,
            List<StoreMembershipDto> storeMemberships,
            String status
    ) {
    }

    record AddressSummary(
            String addressId,
            String recipientName,
            String recipientPhone,
            String addressLine,
            double latitude,
            double longitude
    ) {
    }

    Optional<PrincipalSummary> findPrincipal(String userId);

    boolean hasStoreAccess(String userId, String storeId);

    Optional<AddressSummary> findOwnedAddress(String userId, String addressId);
}
