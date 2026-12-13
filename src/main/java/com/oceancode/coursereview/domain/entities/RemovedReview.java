package com.oceancode.coursereview.domain.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

/**
 * A copy of a review an admin took down. Holds plain values rather than relations, so the
 * record survives even if the author's account is deleted later.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "removed_reviews")
public class RemovedReview {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private UUID reviewId;

    private UUID courseId;

    private String courseCode;  // "COMP 1405"

    private String courseName;

    @Column(length = 1000)
    private String content;

    private Integer rating;

    private Integer difficulty;

    private Integer workload;

    private Boolean anonymous;

    private Instant datePosted;

    private UUID authorId;

    private String authorName;

    private String authorEmail;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(nullable = false)
    private String removedBy;

    @Column(nullable = false)
    private Instant removedAt;
}
