package com.cssim.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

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
}
