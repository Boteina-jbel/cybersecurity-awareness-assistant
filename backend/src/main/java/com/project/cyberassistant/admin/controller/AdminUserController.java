package com.project.cyberassistant.admin.controller;

import com.project.cyberassistant.admin.dto.AdminUserDto;
import com.project.cyberassistant.admin.dto.UpdateUserStatusRequest;
import com.project.cyberassistant.admin.service.AdminService;
import com.project.cyberassistant.common.constants.ApiPaths;
import com.project.cyberassistant.common.response.PageResponse;
import com.project.cyberassistant.security.userdetails.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(ApiPaths.ADMIN + "/users")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - User Management", description = "ROLE_ADMIN endpoints for inspecting and managing user accounts")
public class AdminUserController {

    private final AdminService adminService;

    public AdminUserController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping
    @Operation(summary = "List application users")
    public ResponseEntity<PageResponse<AdminUserDto>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ResponseEntity.ok(adminService.listUsers(PageRequest.of(Math.max(page, 0), safeSize)));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Enable or disable a user account")
    public ResponseEntity<AdminUserDto> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserStatusRequest request,
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(adminService.updateUserEnabledStatus(id, principal.getId(), request.enabled()));
    }
}
