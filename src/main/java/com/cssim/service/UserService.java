package com.cssim.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.cssim.exception.ConflictException;
import com.cssim.exception.NotFoundException;
import com.cssim.model.Role;
import com.cssim.model.User;
import com.cssim.repository.UserRepository;
import com.cssim.web.dto.RegisterRequest;

@Service
public class UserService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** FR-1. The raw password is hashed before it is ever written (NFR-3). */
    public User register(RegisterRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("That username is already taken.");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account already exists for that email address.");
        }

        User user = new User(username, email, passwordEncoder.encode(request.password()), Role.USER);
        return userRepository.save(user);
    }

    public User requireById(String userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found: " + userId));
    }

    public void recordFailedLogin(String username) {
        userRepository.findByUsername(username).ifPresent(user -> {
            // Only increment if not currently locked. If locked, the lock duration handles it.
            if (user.getLockedUntil() == null || Instant.now().isAfter(user.getLockedUntil())) {
                user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
                if (user.getFailedLoginAttempts() >= 5) {
                    user.setLockedUntil(Instant.now().plus(15, ChronoUnit.MINUTES));
                }
                userRepository.save(user);
            }
        });
    }

    public void recordSuccessfulLogin(String username) {
        userRepository.findByUsername(username).ifPresent(user -> {
            if (user.getFailedLoginAttempts() > 0 || user.getLockedUntil() != null) {
                user.setFailedLoginAttempts(0);
                user.setLockedUntil(null);
                userRepository.save(user);
            }
        });
    }
}
