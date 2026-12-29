package ug.bankflow.auth.controller;

import java.util.List;
import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ug.bankflow.auth.dto.AdminUpdateUserRequest;
import ug.bankflow.auth.dto.AdminUserResponse;
import ug.bankflow.auth.dto.UpdateEnabledRequest;
import ug.bankflow.auth.dto.UpdateRoleRequest;
import ug.bankflow.auth.dto.UserMessageResponse;
import ug.bankflow.auth.service.AdminService;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public List<AdminUserResponse> getAllUsers() {
        return adminService.getAllUsers();
    }

    @GetMapping("/users/{id}")
    public AdminUserResponse getUser(@PathVariable Long id) {
        return adminService.getUser(id);
    }

    @PutMapping("/users/{id}")
    public AdminUserResponse updateUser(
            @PathVariable Long id,
            @Valid @RequestBody AdminUpdateUserRequest request) {

        return adminService.updateUser(id, request);
    }

    @PatchMapping("/users/{id}/role")
    public AdminUserResponse updateRole(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRoleRequest request,
            @AuthenticationPrincipal UserDetails principal) {

        return adminService.updateRole(
                id,
                request,
                principal.getUsername());
    }

    @PatchMapping("/users/{id}/enabled")
    public AdminUserResponse updateEnabled(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEnabledRequest request,
            @AuthenticationPrincipal UserDetails principal) {

        return adminService.updateEnabled(
                id,
                request,
                principal.getUsername());
    }

    @DeleteMapping("/users/{id}")
    public UserMessageResponse deleteUser(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails principal) {

        return adminService.deleteUser(
                id,
                principal.getUsername());
    }
}