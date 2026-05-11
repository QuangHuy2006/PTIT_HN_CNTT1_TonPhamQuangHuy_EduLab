package com.university.mentoring.repository;

import com.university.mentoring.entity.Lecturer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LecturerRepository extends JpaRepository<Lecturer, Long> {

    Optional<Lecturer> findByUser_UserId(Long userId);

    List<Lecturer> findByDepartment_DeptId(Long deptId);

    boolean existsByUser_UserId(Long userId);
}
