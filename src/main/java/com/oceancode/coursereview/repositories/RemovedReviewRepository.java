package com.oceancode.coursereview.repositories;

import com.oceancode.coursereview.domain.entities.RemovedReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface RemovedReviewRepository extends JpaRepository<RemovedReview, UUID> {
}
