package ug.bankflow.auth.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import ug.bankflow.auth.dto.AdminUpdateUserRequest;
import ug.bankflow.auth.dto.AdminUserResponse;
import ug.bankflow.auth.dto.UpdateEnabledRequest;
import ug.bankflow.auth.dto.UpdateRoleRequest;
import ug.bankflow.auth.dto.UserMessageResponse;
import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.user.Role;
import ug.bankflow.auth.user.User;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final UserService userService;

    public AdminService(
            UserRepository userRepository,
            UserService userService) {

        this.userRepository = userRepository;
        this.userService = userService;
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .filter(user -> user.getDeletedAt() == null)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminUserResponse getUser(Long id) {

        return toResponse(findActiveUser(id));
    }

    @Transactional
    public AdminUserResponse updateUser(
            Long id,
            AdminUpdateUserRequest request) {

        User user = findActiveUser(id);

        user.setFullName(request.fullName().trim());

        return toResponse(userRepository.save(user));
    }

    @Transactional
    public AdminUserResponse updateRole(
            Long id,
            UpdateRoleRequest request,
            String administratorEmail) {

        User user = findActiveUser(id);

        if (user.getEmail().equalsIgnoreCase(administratorEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot change your own administrator role");
        }

        if (user.getRole() == request.role()) {
            return toResponse(user);
        }

        if (user.getRole() == Role.ADMIN
                && request.role() == Role.USER
                && user.isEnabled()
                && userRepository.countByRoleAndEnabledTrueAndDeletedAtIsNull(
                        Role.ADMIN) <= 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The last enabled administrator cannot be demoted");
        }

        user.setRole(request.role());

        return toResponse(userRepository.save(user));
    }

    @Transactional
    public AdminUserResponse updateEnabled(
            Long id,
            UpdateEnabledRequest request,
            String administratorEmail) {

        User user = findActiveUser(id);

        if (user.getEmail().equalsIgnoreCase(administratorEmail)
                && !request.enabled()) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You cannot disable your own administrator account");
        }

        // User entity uses isEnabled(), not getEnabled().
        if (user.isEnabled() == request.enabled()) {
            return toResponse(user);
        }

        if (user.getRole() == Role.ADMIN
                && user.isEnabled()
                && !request.enabled()
                && userRepository.countByRoleAndEnabledTrueAndDeletedAtIsNull(
                        Role.ADMIN) <= 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The last enabled administrator cannot be disabled");
        }

        user.setEnabled(request.enabled());

        if (!request.enabled()) {
            userService.revokeTokens(user);
        }

        return toResponse(userRepository.save(user));
    }

    @Transactional
    public UserMessageResponse deleteUser(
            Long id,
            String administratorEmail) {

        User user = findActiveUser(id);

        if (user.getEmail().equalsIgnoreCase(administratorEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Use the self-service account closure endpoint to close your own account");
        }

        userService.closeAccount(user);

        return new UserMessageResponse(
                "User account closed successfully.");
    }

    private User findActiveUser(Long id) {

        return userRepository.findById(id)
                .filter(user -> user.getDeletedAt() == null)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "User not found"));
    }

    private AdminUserResponse toResponse(User user) {

        return new AdminUserResponse(
                Long.valueOf(user.getId()),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isEnabled(),
                user.isEmailVerified(),
                user.getCreatedAt(),
                user.getDeletedAt()
        );
    }
}