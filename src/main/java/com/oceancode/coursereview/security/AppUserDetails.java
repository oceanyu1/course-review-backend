package com.oceancode.coursereview.security;

import com.oceancode.coursereview.domain.entities.User;
import lombok.Getter;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.time.Instant;
import java.util.List;

@Getter
public class AppUserDetails extends org.springframework.security.core.userdetails.User {

    private final Instant passwordChangedAt;

    public AppUserDetails(User user) {
        super(user.getEmail(), user.getPassword(),
                List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
        this.passwordChangedAt = user.getPasswordChangedAt();
    }
}
