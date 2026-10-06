package com.cssim.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.cssim.exception.ConflictException;
import com.cssim.model.Role;
import com.cssim.model.User;
import com.cssim.repository.UserRepository;
import com.cssim.web.dto.RegisterRequest;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, passwordEncoder);
    }

    @Test
    void registerSuccessfullyCreatesAndSavesUser() {
        RegisterRequest request = new RegisterRequest(" newstudent ", " STUDENT@EXAMPLE.COM ", "Secret123!");

        when(userRepository.existsByUsername("newstudent")).thenReturn(false);
        when(userRepository.existsByEmail("student@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret123!")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId("generated-user-id");
            return user;
        });

        User registeredUser = userService.register(request);

        assertThat(registeredUser.getId()).isEqualTo("generated-user-id");
        assertThat(registeredUser.getUsername()).isEqualTo("newstudent");
        assertThat(registeredUser.getEmail()).isEqualTo("student@example.com");
        assertThat(registeredUser.getPasswordHash()).isEqualTo("hashed-password");
        assertThat(registeredUser.getRole()).isEqualTo(Role.USER);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getUsername()).isEqualTo("newstudent");
        assertThat(savedUser.getEmail()).isEqualTo("student@example.com");
        assertThat(savedUser.getPasswordHash()).isEqualTo("hashed-password");
        assertThat(savedUser.getRole()).isEqualTo(Role.USER);
    }

    @Test
    void registerThrowsConflictExceptionWhenUsernameAlreadyExists() {
        RegisterRequest request = new RegisterRequest("existingUser", "newemail@example.com", "Secret123!");

        when(userRepository.existsByUsername("existingUser")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("That username is already taken.");

        verify(userRepository, never()).existsByEmail(any());
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerThrowsConflictExceptionWhenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest("newUser", "EXISTING@EXAMPLE.COM", "Secret123!");

        when(userRepository.existsByUsername("newUser")).thenReturn(false);
        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.register(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("An account already exists for that email address.");

        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).save(any());
    }

    @Test
    void recordFailedLoginIncrementsCount() {
        User user = new User("testuser", "test@test.com", "hash", Role.USER);
        user.setFailedLoginAttempts(3);
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));

        userService.recordFailedLogin("testuser");

        assertThat(user.getFailedLoginAttempts()).isEqualTo(4);
        assertThat(user.getLockedUntil()).isNull();
        verify(userRepository).save(user);
    }

    @Test
    void recordFailedLoginLocksAccountAt5Attempts() {
        User user = new User("testuser", "test@test.com", "hash", Role.USER);
        user.setFailedLoginAttempts(4);
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));

        userService.recordFailedLogin("testuser");

        assertThat(user.getFailedLoginAttempts()).isEqualTo(5);
        assertThat(user.getLockedUntil()).isNotNull();
        assertThat(user.getLockedUntil()).isAfter(Instant.now());
        assertThat(user.getLockedUntil()).isBefore(Instant.now().plus(16, ChronoUnit.MINUTES));
        verify(userRepository).save(user);
    }

    @Test
    void recordFailedLoginDoesNothingIfCurrentlyLocked() {
        User user = new User("testuser", "test@test.com", "hash", Role.USER);
        user.setFailedLoginAttempts(5);
        user.setLockedUntil(Instant.now().plus(10, ChronoUnit.MINUTES));
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));

        userService.recordFailedLogin("testuser");

        assertThat(user.getFailedLoginAttempts()).isEqualTo(5);
        verify(userRepository, never()).save(user);
    }

    @Test
    void recordFailedLoginIncrementsCountIfLockExpired() {
        User user = new User("testuser", "test@test.com", "hash", Role.USER);
        user.setFailedLoginAttempts(5);
        user.setLockedUntil(Instant.now().minus(5, ChronoUnit.MINUTES));
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));

        userService.recordFailedLogin("testuser");

        assertThat(user.getFailedLoginAttempts()).isEqualTo(6);
        assertThat(user.getLockedUntil()).isAfter(Instant.now());
        verify(userRepository).save(user);
    }

    @Test
    void recordSuccessfulLoginResetsCounters() {
        User user = new User("testuser", "test@test.com", "hash", Role.USER);
        user.setFailedLoginAttempts(3);
        user.setLockedUntil(Instant.now().minus(5, ChronoUnit.MINUTES));
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));

        userService.recordSuccessfulLogin("testuser");

        assertThat(user.getFailedLoginAttempts()).isZero();
        assertThat(user.getLockedUntil()).isNull();
        verify(userRepository).save(user);
    }
}
