package com.oceancode.coursereview.controllers;

import com.oceancode.coursereview.domain.dtos.AdminReviewResponse;
import com.oceancode.coursereview.domain.dtos.RemoveReviewRequest;
import com.oceancode.coursereview.domain.entities.Course;
import com.oceancode.coursereview.domain.entities.RemovedReview;
import com.oceancode.coursereview.domain.entities.Review;
import com.oceancode.coursereview.services.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

// SecurityConfig restricts everything under /api/admin to users with the ADMIN role
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/reviews")
    public Page<AdminReviewResponse> searchReviews(
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.searchReviews(query, page, size).map(this::convertToAdminReviewResponse);
    }

    @PostMapping("/reviews/{reviewId}/remove")
    public ResponseEntity<Void> removeReview(
            @PathVariable UUID reviewId,
            @Valid @RequestBody RemoveReviewRequest request,
            Authentication authentication) {
        adminService.removeReview(reviewId, request.getReason(), authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/removed-reviews")
    public Page<RemovedReview> listRemovedReviews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.listRemovedReviews(page, size);
    }

    private AdminReviewResponse convertToAdminReviewResponse(Review review) {
        Course course = review.getCourse();
        return AdminReviewResponse.builder()
                .id(review.getId())
                .courseId(course.getId())
                .courseCode(course.getDepartment().getDepartmentCode() + " " + course.getCourseNumber())
                .courseName(course.getName())
                .content(review.getContent())
                .rating(review.getRating())
                .difficulty(review.getDifficulty())
                .workload(review.getWorkload())
                .anonymous(review.getAnonymous())
                .datePosted(review.getDatePosted())
                .authorName(review.getWrittenBy().getName())
                .authorEmail(review.getWrittenBy().getEmail())
                .build();
    }
}
