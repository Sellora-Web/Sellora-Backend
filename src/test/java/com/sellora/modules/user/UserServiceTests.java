package com.sellora.modules.user;

import com.sellora.common.ApiException;
import com.sellora.modules.user.domain.UserAddressEntity;
import com.sellora.modules.user.domain.UserEntity;
import com.sellora.modules.user.dto.UserDtos.AdminCreateUserRequest;
import com.sellora.modules.user.dto.UserDtos.CreateAddressRequest;
import com.sellora.modules.user.dto.UserDtos.UpdateUserStatusRequest;
import com.sellora.modules.user.repository.UserAddressRepository;
import com.sellora.modules.user.repository.UserRepository;
import com.sellora.modules.user.repository.UserRoleRepository;
import com.sellora.modules.user.service.SessionRevocationPort;
import com.sellora.modules.user.service.StoreMembershipReader;
import com.sellora.modules.user.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTests {

    @Mock UserRepository userRepository;
    @Mock UserRoleRepository userRoleRepository;
    @Mock UserAddressRepository userAddressRepository;
    @Mock StoreMembershipReader storeMembershipReader;
    @Mock SessionRevocationPort sessionRevocationPort;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(
                userRepository,
                userRoleRepository,
                userAddressRepository,
                storeMembershipReader,
                sessionRevocationPort,
                new BCryptPasswordEncoder(4)
        );
    }

    @Test
    void createDefaultAddressClearsPreviousDefault() {
        when(userAddressRepository.save(any(UserAddressEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        var created = userService.createAddress("usr-1", new CreateAddressRequest(
                "Home", "Minh", "0901234567", "123 Nguyen Hue", 10.7769, 106.7009, true
        ));
        assertTrue(created.isDefault());
        assertEquals(10.7769, created.latitude());
        verify(userAddressRepository).clearDefaultForUser(eq("usr-1"), any());
    }

    @Test
    void adminCreateUserRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("mgr@example.com")).thenReturn(true);
        var ex = assertThrows(ApiException.class, () -> userService.adminCreateUser(
                new AdminCreateUserRequest("mgr@example.com", "Str0ngPass!", "Manager", null, Set.of("SELLER"), true)
        ));
        assertEquals(HttpStatus.CONFLICT, ex.getStatus());
    }

    @Test
    void adminSuspendUserRevokesActiveSessions() {
        var user = new UserEntity("usr-1", "s@example.com", "hash", "Staff", null, true, "active", Instant.now());
        when(userRepository.findById("usr-1")).thenReturn(Optional.of(user));
        when(userRoleRepository.findByUserId("usr-1")).thenReturn(List.of());
        when(storeMembershipReader.findByUserId("usr-1")).thenReturn(List.of());

        var updated = userService.adminUpdateUserStatus("usr-1", new UpdateUserStatusRequest("suspended", "Left company"));
        assertEquals("suspended", updated.status());
        verify(sessionRevocationPort).revokeAllForUser("usr-1");
    }
}
