package ug.bankflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
//import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import ug.bankflow.auth.repository.UserRepository;
import ug.bankflow.auth.user.User;

@Configuration
public class ApplicationSecurityBeans {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public UserDetailsService userDetailsService(UserRepository userRepository) {

        return email -> {
            User user = userRepository
                    .findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                    .orElseThrow(() -> new UsernameNotFoundException(
                            "User account not found"));

            return org.springframework.security.core.userdetails.User
                    .withUsername(user.getEmail())
                    .password(user.getPasswordHash())
                    .roles(user.getRole().name())
                    .disabled(!user.isEnabled() || !user.isEmailVerified())
                    .build();
        };
    }
}
