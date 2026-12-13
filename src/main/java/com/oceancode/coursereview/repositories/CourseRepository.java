package com.oceancode.coursereview.repositories;

import com.oceancode.coursereview.domain.entities.Course;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CourseRepository extends JpaRepository<Course, UUID> {
    List<Course> findByDepartment_DepartmentCode(String departmentCode, Sort sort);

    Page<Course> findByDepartment_DepartmentCode(String departmentCode, Pageable pageable);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.course.id = :courseId")
    Double getAverageRatingByCourse_Id(UUID courseId);

    @Query("SELECT c FROM Course c WHERE c.department.departmentCode = :deptCode AND " +
            "(CAST(c.courseNumber AS string) LIKE CONCAT('%', :query, '%') OR " +
            "LOWER(c.name) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Course> searchByQueryAndDepartment(@Param("query") String query,
                                            @Param("deptCode") String departmentCode,
                                            Pageable pageable);

    @Query("SELECT c FROM Course c WHERE " +
            "CAST(c.courseNumber AS string) LIKE CONCAT('%', :query, '%') OR " +
            "LOWER(c.name) LIKE LOWER(CONCAT('%', :query, '%'))")
    Page<Course> searchByQuery(@Param("query") String query,
                               Pageable pageable);
}

