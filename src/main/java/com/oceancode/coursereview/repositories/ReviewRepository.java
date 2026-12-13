package com.oceancode.coursereview.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.query.Param;
import com.oceancode.coursereview.domain.entities.Course;
import com.oceancode.coursereview.domain.entities.Review;
import com.oceancode.coursereview.domain.entities.User;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ReviewRepository extends CrudRepository<Review, UUID> {
    List<Review> findByCourse_Id(UUID courseId, Sort sort);

    boolean existsByCourse_IdAndWrittenBy_Id(UUID courseId, UUID id);

    List<Review> findByWrittenBy_Id(UUID userId);

    void deleteByWrittenBy(User writtenBy);

    @Query("SELECT r.course.id FROM Review r WHERE r.writtenBy = :user")
    List<UUID> findCourseIdsByWrittenBy(User user);

    @EntityGraph(attributePaths = {"writtenBy", "course", "course.department"})
    @Query("SELECT r FROM Review r JOIN r.writtenBy u JOIN r.course c JOIN c.department d WHERE " +
            "LOWER(r.content) LIKE CONCAT('%', :query, '%') OR " +
            "LOWER(u.name) LIKE CONCAT('%', :query, '%') OR " +
            "LOWER(u.email) LIKE CONCAT('%', :query, '%') OR " +
            "LOWER(c.name) LIKE CONCAT('%', :query, '%') OR " +
            "LOWER(CONCAT(d.departmentCode, ' ', CAST(c.courseNumber AS string))) LIKE CONCAT('%', :query, '%')")
    Page<Review> searchForAdmin(@Param("query") String lowerCaseQuery, Pageable pageable);
}
