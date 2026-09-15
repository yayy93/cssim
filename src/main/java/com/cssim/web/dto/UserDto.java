package com.cssim.web.dto;

import com.cssim.model.Role;
import com.cssim.model.User;

public record UserDto(String id, String username, String email, Role role) {

    public static UserDto from(User user) {
        return new UserDto(user.getId(), user.getUsername(), user.getEmail(), user.getRole());
    }
}
