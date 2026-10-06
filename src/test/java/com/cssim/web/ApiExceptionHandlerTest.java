package com.cssim.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import com.cssim.exception.BadRequestException;
import com.cssim.exception.ConflictException;
import com.cssim.exception.ForbiddenException;
import com.cssim.exception.NotFoundException;
import com.cssim.web.dto.ApiError;

class ApiExceptionHandlerTest {

    private ApiExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new ApiExceptionHandler();
    }

    @Test
    void handleNotFoundReturnsNotFoundResponse() {
        NotFoundException ex = new NotFoundException("Resource not found");
        Instant before = Instant.now().minusMillis(100);

        ResponseEntity<ApiError> response = handler.handleNotFound(ex);
        Instant after = Instant.now().plusMillis(100);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        ApiError body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(404);
        assertThat(body.error()).isEqualTo("Not Found");
        assertThat(body.message()).isEqualTo("Resource not found");
        assertThat(body.fieldErrors()).isEmpty();
        assertThat(body.timestamp()).isBetween(before, after);
    }

    @Test
    void handleBadRequestReturnsBadRequestResponse() {
        BadRequestException ex = new BadRequestException("Invalid request data");

        ResponseEntity<ApiError> response = handler.handleBadRequest(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        ApiError body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(400);
        assertThat(body.error()).isEqualTo("Bad Request");
        assertThat(body.message()).isEqualTo("Invalid request data");
        assertThat(body.fieldErrors()).isEmpty();
    }

    @Test
    void handleConflictReturnsConflictResponse() {
        ConflictException ex = new ConflictException("Resource conflict occurred");

        ResponseEntity<ApiError> response = handler.handleConflict(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        ApiError body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(409);
        assertThat(body.error()).isEqualTo("Conflict");
        assertThat(body.message()).isEqualTo("Resource conflict occurred");
        assertThat(body.fieldErrors()).isEmpty();
    }

    @Test
    void handleForbiddenReturnsForbiddenResponse() {
        ForbiddenException ex = new ForbiddenException("Access denied");

        ResponseEntity<ApiError> response = handler.handleForbidden(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        ApiError body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(403);
        assertThat(body.error()).isEqualTo("Forbidden");
        assertThat(body.message()).isEqualTo("Access denied");
        assertThat(body.fieldErrors()).isEmpty();
    }

    @Test
    void handleBadCredentialsWithBadCredentialsExceptionReturnsUnauthorizedResponse() {
        BadCredentialsException ex = new BadCredentialsException("Bad credentials");

        ResponseEntity<ApiError> response = handler.handleBadCredentials(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        ApiError body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(401);
        assertThat(body.error()).isEqualTo("Unauthorized");
        assertThat(body.message()).isEqualTo("Incorrect username or password.");
        assertThat(body.fieldErrors()).isEmpty();
    }

    @Test
    void handleBadCredentialsWithUsernameNotFoundExceptionReturnsUnauthorizedResponse() {
        UsernameNotFoundException ex = new UsernameNotFoundException("User not found");

        ResponseEntity<ApiError> response = handler.handleBadCredentials(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        ApiError body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(401);
        assertThat(body.error()).isEqualTo("Unauthorized");
        assertThat(body.message()).isEqualTo("Incorrect username or password.");
        assertThat(body.fieldErrors()).isEmpty();
    }

    @Test
    void handleValidationReturnsBadRequestWithFieldErrors() {
        MethodArgumentNotValidException ex = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);

        FieldError fieldError1 = new FieldError("objectName", "username", "Username is required");
        FieldError fieldError2 = new FieldError("objectName", "password", "Password must be at least 8 characters");
        // Duplicate field error to test putIfAbsent behavior
        FieldError fieldError1Duplicate = new FieldError("objectName", "username", "Second error on username");

        when(ex.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError1, fieldError2, fieldError1Duplicate));

        ResponseEntity<ApiError> response = handler.handleValidation(ex);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        ApiError body = response.getBody();
        assertThat(body).isNotNull();
        assertThat(body.status()).isEqualTo(400);
        assertThat(body.error()).isEqualTo("Bad Request");
        assertThat(body.message()).isEqualTo("Please correct the highlighted fields.");
        assertThat(body.fieldErrors()).hasSize(2);
        assertThat(body.fieldErrors()).containsEntry("username", "Username is required");
        assertThat(body.fieldErrors()).containsEntry("password", "Password must be at least 8 characters");
    }
}
