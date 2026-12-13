package com.oceancode.coursereview.services;

import com.oceancode.coursereview.domain.entities.RemovedReview;
import com.oceancode.coursereview.domain.entities.Review;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface AdminService {
    Page<Review> searchReviews(String query, int page, int size);
    Page<RemovedReview> listRemovedReviews(int page, int size);
    void removeReview(UUID reviewId, String reason, String adminEmail);
}
