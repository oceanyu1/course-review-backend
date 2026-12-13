package com.oceancode.coursereview.domain.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password;

    private String name;
    private String program;  // "Computer Science", etc.
    private Integer year;

    @Enumerated(EnumType.STRING)
    private Role role = Role.USER;

    // Null until the user opens a link sent to their address. Needed to post reviews.
    private Instant emailVerifiedAt;

    // Logins from before this moment stop working. Null if the password was never reset.
    private Instant passwordChangedAt;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @PrePersist
    private void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
