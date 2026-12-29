package ug.bankflow.config;

import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.user.Role;
import ug.bankflow.auth.user.User;

@Component
public class AdminBootstrap implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${bankflow.admin.bootstrap-email:}")
    private String adminEmail;

    @Value("${bankflow.admin.bootstrap-password:}")
    private String adminPassword;

    public AdminBootstrap(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        String email = adminEmail == null
                ? ""
                : adminEmail.trim().toLowerCase(Locale.ROOT);

        String password = adminPassword == null
                ? ""
                : adminPassword;

        // Bootstrap is optional.
        if (email.isBlank() && password.isBlank()) {
            return;
        }

        // Both configuration values must be provided together.
        if (email.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                    "Both BANKFLOW_ADMIN_EMAIL and BANKFLOW_ADMIN_PASSWORD must be configured.");
        }

        // Enforce a strong initial administrator password.
        if (password.length() < 12 || password.length() > 72) {
            throw new IllegalStateException(
                    "Bootstrap administrator password must be between 12 and 72 characters.");
        }

        // Check whether an account already exists.
        Optional<User> existingUser =
                userRepository.findByEmailIgnoreCase(email);

        if (existingUser.isPresent()) {

            User user = existingUser.get();

            // Never automatically promote an ordinary user.
            if (user.getRole() != Role.ADMIN) {
                throw new IllegalStateException(
                        "Bootstrap email already belongs to a non-admin account. "
                        + "Use a dedicated administrator email or promote the account "
                        + "through the authorized admin management process.");
            }

            // Existing administrator: do not recreate, re-enable,
            // or reset the password.
            return;
        }

        // Create the initial administrator.
        User admin = new User();

        admin.setFullName("BankFlow Administrator");
        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        admin.setEnabled(true);
        admin.setEmailVerified(true);

        userRepository.save(admin);
    }
}
