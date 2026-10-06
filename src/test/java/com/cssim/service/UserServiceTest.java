package com.cssim.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
}
