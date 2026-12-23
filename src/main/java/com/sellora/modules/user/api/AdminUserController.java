package com.sellora.modules.user.api;

import com.sellora.common.PageResponse;
import com.sellora.modules.user.dto.UserDtos.AdminCreateUserRequest;
import com.sellora.modules.user.dto.UserDtos.UpdateUserStatusRequest;
import com.sellora.modules.user.dto.UserDtos.UserProfileDto;
import com.sellora.modules.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserProfileDto adminCreateUser(@Valid @RequestBody AdminCreateUserRequest request) {
        return userService.adminCreateUser(request);
    }

    @GetMapping
    public PageResponse<UserProfileDto> adminListUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Boolean emailVerified,
            @RequestParam(required = false) String q
    ) {
        return userService.adminListUsers(page, size, role, status, emailVerified, q);
    }

    @GetMapping("/{userId}")
    public UserProfileDto adminGetUser(@PathVariable String userId) {
        return userService.adminGetUser(userId);
    }

    @PatchMapping("/{userId}/status")
    public UserProfileDto adminUpdateUserStatus(
            @PathVariable String userId,
            @Valid @RequestBody UpdateUserStatusRequest request
    ) {
        return userService.adminUpdateUserStatus(userId, request);
    }
}
