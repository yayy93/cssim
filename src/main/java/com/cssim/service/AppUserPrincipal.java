package com.cssim.service;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.cssim.model.Role;
import com.cssim.model.User;

/**
 * The authenticated user as Spring Security holds it. Carrying the Mongo id here means
 * controllers can identify the caller without an extra database read on every request.
 */
public class AppUserPrincipal implements UserDetails {

    private final String userId;

    private final String username;

    private final String passwordHash;

    private final Role role;

    private final java.time.Instant lockedUntil;

    public AppUserPrincipal(User user) {
        this.userId = user.getId();
        this.username = user.getUsername();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole();
        this.lockedUntil = user.getLockedUntil();
    }

    public String getUserId() {
        return userId;
    }

    public Role getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonLocked() {
        if (lockedUntil == null) {
            return true;
        }
        return java.time.Instant.now().isAfter(lockedUntil);
    }
}
