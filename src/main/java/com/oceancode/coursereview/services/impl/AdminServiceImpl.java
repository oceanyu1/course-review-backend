package com.oceancode.coursereview.services.impl;

import com.oceancode.coursereview.domain.entities.Course;
import com.oceancode.coursereview.domain.entities.RemovedReview;
import com.oceancode.coursereview.domain.entities.Review;
import com.oceancode.coursereview.domain.entities.User;
import com.oceancode.coursereview.exceptions.ReviewNotFoundException;
import com.oceancode.coursereview.repositories.RemovedReviewRepository;
import com.oceancode.coursereview.repositories.ReviewRepository;
import com.oceancode.coursereview.services.AdminService;
import com.oceancode.coursereview.services.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ReviewRepository reviewRepository;
    private final RemovedReviewRepository removedReviewRepository;
    private final CourseService courseService;

    @Override
    public Page<Review> searchReviews(String query, int page, int size) {
        return reviewRepository.searchForAdmin(query.trim().toLowerCase(), newestFirst(page, size, "datePosted"));
    }

    @Override
    public Page<RemovedReview> listRemovedReviews(int page, int size) {
        return removedReviewRepository.findAll(newestFirst(page, size, "removedAt"));
    }

    @Override
    @Transactional
    public void removeReview(UUID reviewId, String reason, String adminEmail) {
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ReviewNotFoundException("Review does not exist"));
        Course course = review.getCourse();
        User author = review.getWrittenBy();

        removedReviewRepository.save(RemovedReview.builder()
                .reviewId(review.getId())
                .courseId(course.getId())
                .courseCode(course.getDepartment().getDepartmentCode() + " " + course.getCourseNumber())
                .courseName(course.getName())
                .content(review.getContent())
                .rating(review.getRating())
                .difficulty(review.getDifficulty())
                .workload(review.getWorkload())
                .anonymous(review.getAnonymous())
                .datePosted(review.getDatePosted())
                .authorId(author.getId())
                .authorName(author.getName())
                .authorEmail(author.getEmail())
                .reason(reason.trim())
                .removedBy(adminEmail)
                .removedAt(Instant.now())
                .build());

        reviewRepository.delete(review);
        courseService.updateCourseAverageRating(course.getId());
    }

    private PageRequest newestFirst(int page, int size, String dateField) {
        Sort sort = Sort.by(dateField).descending().and(Sort.by("id"));
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE), sort);
    }
}
