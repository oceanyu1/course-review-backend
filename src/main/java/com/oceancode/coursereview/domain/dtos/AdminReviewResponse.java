package com.oceancode.coursereview.domain.dtos;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

// Admin only: always includes the real author, even for anonymous reviews
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AdminReviewResponse {
    private UUID id;
    private UUID courseId;
    private String courseCode;
    private String courseName;
    private String content;
    private Integer rating;
    private Integer difficulty;
    private Integer workload;
    private Boolean anonymous;
    private Instant datePosted;
    private String authorName;
    private String authorEmail;
}
