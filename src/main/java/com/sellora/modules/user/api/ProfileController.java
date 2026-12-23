package com.sellora.modules.user.api;

import com.sellora.common.SecurityUtils;
import com.sellora.modules.user.dto.UserDtos.AddressDto;
import com.sellora.modules.user.dto.UserDtos.AddressListDto;
import com.sellora.modules.user.dto.UserDtos.ChangePasswordRequest;
import com.sellora.modules.user.dto.UserDtos.CreateAddressRequest;
import com.sellora.modules.user.dto.UserDtos.UpdateAddressRequest;
import com.sellora.modules.user.dto.UserDtos.UpdateProfileRequest;
import com.sellora.modules.user.dto.UserDtos.UserProfileDto;
import com.sellora.modules.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shared")
public class ProfileController {

    private final UserService userService;

    public ProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/profile")
    public UserProfileDto getMyProfile() {
        return userService.getProfile(SecurityUtils.currentUserId());
    }

    @PatchMapping("/profile")
    public UserProfileDto updateMyProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return userService.updateProfile(SecurityUtils.currentUserId(), request);
    }

    @PutMapping("/profile/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeMyPassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(SecurityUtils.currentUserId(), request);
    }

    @GetMapping("/addresses")
    public AddressListDto listMyAddresses() {
        return userService.listAddresses(SecurityUtils.currentUserId());
    }

    @PostMapping("/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public AddressDto createMyAddress(@Valid @RequestBody CreateAddressRequest request) {
        return userService.createAddress(SecurityUtils.currentUserId(), request);
    }

    @PatchMapping("/addresses/{addressId}")
    public AddressDto updateMyAddress(
            @PathVariable String addressId,
            @Valid @RequestBody UpdateAddressRequest request
    ) {
        return userService.updateAddress(SecurityUtils.currentUserId(), addressId, request);
    }

    @DeleteMapping("/addresses/{addressId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMyAddress(@PathVariable String addressId) {
        userService.deleteAddress(SecurityUtils.currentUserId(), addressId);
    }
}
