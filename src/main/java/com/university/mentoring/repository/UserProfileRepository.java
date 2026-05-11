package com.university.mentoring.repository;

import com.university.mentoring.entity.UserProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {

    Optional<UserProfile> findByUser_UserId(Long userId);

    Optional<UserProfile> findByEmail(String email);

    boolean existsByEmail(String email);
}
