package com.sellora.modules.user.service;

import com.sellora.common.ApiException;
import com.sellora.common.IdGenerator;
import com.sellora.common.PageResponse;
import com.sellora.modules.user.domain.UserAddressEntity;
import com.sellora.modules.user.domain.UserEntity;
import com.sellora.modules.user.domain.UserRoleEntity;
import com.sellora.modules.user.dto.UserDtos.AddressDto;
import com.sellora.modules.user.dto.UserDtos.AddressListDto;
import com.sellora.modules.user.dto.UserDtos.AdminCreateUserRequest;
import com.sellora.modules.user.dto.UserDtos.ChangePasswordRequest;
import com.sellora.modules.user.dto.UserDtos.CreateAddressRequest;
import com.sellora.modules.user.dto.UserDtos.StoreMembershipDto;
import com.sellora.modules.user.dto.UserDtos.UpdateAddressRequest;
import com.sellora.modules.user.dto.UserDtos.UpdateProfileRequest;
import com.sellora.modules.user.dto.UserDtos.UpdateUserStatusRequest;
import com.sellora.modules.user.dto.UserDtos.UserProfileDto;
import com.sellora.modules.user.repository.UserAddressRepository;
import com.sellora.modules.user.repository.UserRepository;
import com.sellora.modules.user.repository.UserRoleRepository;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class UserService implements IdentityQueryService {

    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserAddressRepository userAddressRepository;
    private final StoreMembershipReader storeMembershipReader;
    private final SessionRevocationPort sessionRevocationPort;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            UserRoleRepository userRoleRepository,
            UserAddressRepository userAddressRepository,
            StoreMembershipReader storeMembershipReader,
            SessionRevocationPort sessionRevocationPort,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
        this.userAddressRepository = userAddressRepository;
        this.storeMembershipReader = storeMembershipReader;
        this.sessionRevocationPort = sessionRevocationPort;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public UserProfileDto getProfile(String userId) {
        UserEntity user = findUserOr404(userId);
        return toProfileDto(user);
    }

    @Transactional
    public UserProfileDto updateProfile(String userId, UpdateProfileRequest request) {
        UserEntity user = findUserOr404(userId);
        user.updateProfile(
                trimOrNull(request.fullName()),
                trimOrNull(request.phone()),
                trimOrNull(request.avatarUrl()),
                Instant.now()
        );
        return toProfileDto(user);
    }

    @Transactional
    public void changePassword(String userId, ChangePasswordRequest request) {
        UserEntity user = findUserOr404(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "invalid_current_password", "Current password is incorrect.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()), Instant.now());
        sessionRevocationPort.revokeAllForUser(userId);
    }

    @Transactional(readOnly = true)
    public AddressListDto listAddresses(String userId) {
        List<AddressDto> items = userAddressRepository.findByUserIdOrderByIsDefaultDescCreatedAtDesc(userId)
                .stream()
                .map(this::toAddressDto)
                .toList();
        return new AddressListDto(items);
    }

    @Transactional
    public AddressDto createAddress(String userId, CreateAddressRequest request) {
        Instant now = Instant.now();
        boolean makeDefault = Boolean.TRUE.equals(request.isDefault());
        if (makeDefault) {
            userAddressRepository.clearDefaultForUser(userId, now);
        }
        var address = new UserAddressEntity(
                IdGenerator.nextId("addr"),
                userId,
                request.label().trim(),
                request.recipientName().trim(),
                request.recipientPhone().trim(),
                request.addressLine().trim(),
                request.latitude(),
                request.longitude(),
                makeDefault,
                now
        );
        return toAddressDto(userAddressRepository.save(address));
    }

    @Transactional
    public AddressDto updateAddress(String userId, String addressId, UpdateAddressRequest request) {
        UserAddressEntity address = userAddressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "Address not found."));
        Instant now = Instant.now();
        if (Boolean.TRUE.equals(request.isDefault())) {
            userAddressRepository.clearDefaultForUser(userId, now);
        }
        address.update(
                trimOrNull(request.label()),
                trimOrNull(request.recipientName()),
                trimOrNull(request.recipientPhone()),
                trimOrNull(request.addressLine()),
                request.latitude(),
                request.longitude(),
                request.isDefault(),
                now
        );
        return toAddressDto(address);
    }

    @Transactional
    public void deleteAddress(String userId, String addressId) {
        UserAddressEntity address = userAddressRepository.findByIdAndUserId(addressId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "Address not found."));
        userAddressRepository.delete(address);
    }

    @Transactional
    public UserProfileDto adminCreateUser(AdminCreateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "email_exists", "An account with this email already exists.");
        }
        Instant now = Instant.now();
        var user = new UserEntity(
                IdGenerator.nextId("usr"),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.fullName().trim(),
                trimOrNull(request.phone()),
                request.emailVerified() == null || request.emailVerified(),
                "active",
                now
        );
        userRepository.save(user);

        List<UserRoleEntity> roleEntities = request.roles().stream()
                .map(role -> new UserRoleEntity(user.getId(), role, now))
                .toList();
        userRoleRepository.saveAll(roleEntities);
        return toProfileDto(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserProfileDto> adminListUsers(
            int page,
            int size,
            String role,
            String status,
            Boolean emailVerified,
            String query
    ) {
        int clampedSize = Math.min(Math.max(size, 1), 100);
        int clampedPage = Math.max(page, 0);
        Specification<UserEntity> spec = (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (emailVerified != null) {
                predicates.add(cb.equal(root.get("emailVerified"), emailVerified));
            }
            if (query != null && !query.isBlank()) {
                String pattern = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(root.get("fullName")), pattern)
                ));
            }
            if (role != null && !role.isBlank()) {
                Subquery<String> sub = cq.subquery(String.class);
                var roleRoot = sub.from(UserRoleEntity.class);
                sub.select(roleRoot.get("userId"))
                        .where(cb.equal(roleRoot.get("role"), role), cb.equal(roleRoot.get("userId"), root.get("id")));
                predicates.add(cb.exists(sub));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<UserEntity> result = userRepository.findAll(
                spec,
                PageRequest.of(clampedPage, clampedSize, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        List<UserProfileDto> items = result.getContent().stream().map(this::toProfileDto).toList();
        return new PageResponse<>(
                items,
                new PageResponse.PageMeta(result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages())
        );
    }

    @Transactional(readOnly = true)
    public UserProfileDto adminGetUser(String userId) {
        return toProfileDto(findUserOr404(userId));
    }

    @Transactional
    public UserProfileDto adminUpdateUserStatus(String userId, UpdateUserStatusRequest request) {
        UserEntity user = findUserOr404(userId);
        user.updateStatus(request.status(), trimOrNull(request.reason()), Instant.now());
        if ("suspended".equals(request.status())) {
            sessionRevocationPort.revokeAllForUser(userId);
        }
        return toProfileDto(user);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PrincipalSummary> findPrincipal(String userId) {
        return userRepository.findById(userId).map(user -> new PrincipalSummary(
                user.getId(),
                user.getEmail(),
                user.isEmailVerified(),
                loadRoles(user.getId()),
                storeMembershipReader.findByUserId(user.getId()),
                user.getStatus()
        ));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasStoreAccess(String userId, String storeId) {
        return storeMembershipReader.hasActiveStoreAccess(userId, storeId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AddressSummary> findOwnedAddress(String userId, String addressId) {
        return userAddressRepository.findByIdAndUserId(addressId, userId)
                .map(a -> new AddressSummary(
                        a.getId(),
                        a.getRecipientName(),
                        a.getRecipientPhone(),
                        a.getAddressLine(),
                        a.getLatitude(),
                        a.getLongitude()
                ));
    }

    public UserProfileDto toProfileDto(UserEntity user) {
        List<String> roles = loadRoles(user.getId());
        List<StoreMembershipDto> memberships = storeMembershipReader.findByUserId(user.getId());
        return new UserProfileDto(
                user.getId(),
                user.getEmail(),
                user.isEmailVerified(),
                user.getFullName(),
                user.getPhone(),
                user.getAvatarUrl(),
                roles,
                memberships,
                user.getStatus(),
                user.getCreatedAt()
        );
    }

    public List<String> loadRoles(String userId) {
        return userRoleRepository.findByUserId(userId).stream()
                .map(UserRoleEntity::getRole)
                .sorted()
                .toList();
    }

    private UserEntity findUserOr404(String userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "not_found", "User not found."));
    }

    private AddressDto toAddressDto(UserAddressEntity a) {
        return new AddressDto(
                a.getId(),
                a.getLabel(),
                a.getRecipientName(),
                a.getRecipientPhone(),
                a.getAddressLine(),
                a.getLatitude(),
                a.getLongitude(),
                a.isDefault(),
                a.getCreatedAt()
        );
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
