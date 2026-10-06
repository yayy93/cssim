package com.cssim.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import com.cssim.model.Role;
import com.cssim.model.User;
import com.cssim.service.AppUserPrincipal;
import com.cssim.service.UserService;
import com.cssim.web.dto.LoginRequest;

@ExtendWith(MockitoExtension.class)
class AuthControllerLockoutTest {

    @Mock
    private UserService userService;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private SecurityContextRepository securityContextRepository;

    private AuthController authController;

    @BeforeEach
    void setUp() {
        authController = new AuthController(userService, authenticationManager, securityContextRepository);
    }

    @Test
    void successfulLoginCallsRecordSuccessfulLogin() {
        User user = new User("lockout_tester", "test@example.com", "hash", Role.USER);
        user.setId("user123");
        AppUserPrincipal principal = new AppUserPrincipal(user);
        Authentication auth = new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());

        when(authenticationManager.authenticate(any())).thenReturn(auth);
        when(userService.requireById("user123")).thenReturn(user);

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        authController.login(new LoginRequest("lockout_tester", "Password123!"), request, response);

        verify(userService).recordSuccessfulLogin("lockout_tester");
    }

    @Test
    void failedLoginCallsRecordFailedLogin() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        try {
            authController.login(new LoginRequest("lockout_tester", "wrongpassword"), request, response);
        } catch (BadCredentialsException ex) {
            // expected
        }

        verify(userService).recordFailedLogin("lockout_tester");
    }

    @Test
    void lockedAccountThrowsLockedException() {
        when(authenticationManager.authenticate(any())).thenThrow(new LockedException("User account is locked"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        try {
            authController.login(new LoginRequest("lockout_tester", "Password123!"), request, response);
            assertThat(false).isTrue(); // Should not reach here
        } catch (LockedException ex) {
            assertThat(ex.getMessage()).isEqualTo("User account is locked");
        }
    }
}
