package com.oceancode.coursereview.domain.dtos;

import com.oceancode.coursereview.domain.entities.Role;
import com.oceancode.coursereview.domain.entities.User;

import java.util.UUID;

public record CurrentUserResponse(UUID id, String email, String name, String program, Integer year,
                                  Role role, boolean emailVerified) {

    public static CurrentUserResponse from(User user) {
        return new CurrentUserResponse(user.getId(), user.getEmail(), user.getName(), user.getProgram(),
                user.getYear(), user.getRole(), user.getEmailVerifiedAt() != null);
    }
}
