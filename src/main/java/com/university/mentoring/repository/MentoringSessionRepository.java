package com.university.mentoring.repository;

import com.university.mentoring.entity.MentoringSession;
import com.university.mentoring.enums.SessionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface MentoringSessionRepository extends JpaRepository<MentoringSession, Long> {

    java.util.Optional<MentoringSession> findByLecturer_LecturerIdAndSessionDateAndStartTime(
            Long lecturerId, LocalDate sessionDate, LocalTime startTime);

    List<MentoringSession> findByStudent_UserIdOrderBySessionDateDesc(Long studentId);

    List<MentoringSession> findByLecturer_LecturerIdAndStatus(Long lecturerId, SessionStatus status);
    
    List<MentoringSession> findByLecturer_User_UserIdAndStatusIn(Long userId, java.util.Collection<SessionStatus> statuses);

    Page<MentoringSession> findByLecturer_User_UserIdAndStatusIn(Long userId, java.util.Collection<SessionStatus> statuses, Pageable pageable);

    List<MentoringSession> findByStudent_UserIdAndStatus(Long studentId, SessionStatus status);

    Page<MentoringSession> findByStudent_UserIdAndStatus(Long studentId, SessionStatus status, Pageable pageable);

    List<MentoringSession> findByStudent_UserIdAndStatusIn(Long studentId, java.util.Collection<SessionStatus> statuses);

    @Query("SELECT ms FROM MentoringSession ms " +
           "JOIN FETCH ms.lecturer l " +
           "JOIN FETCH l.user " +
           "JOIN FETCH l.department " +
           "JOIN FETCH ms.student " +
           "WHERE ms.student.userId = :studentId " +
           "AND ms.status IN ('COMPLETED', 'PENDING_PAYMENT')")
    Page<MentoringSession> findCompletedSessionsWithDetailsByStudentId(@Param("studentId") Long studentId, Pageable pageable);

    @Query("SELECT ms FROM MentoringSession ms " +
           "JOIN FETCH ms.lecturer l " +
           "JOIN FETCH l.user " +
           "JOIN FETCH l.department " +
           "JOIN FETCH ms.student " +
           "WHERE ms.student.userId = :studentId " +
           "AND ms.status IN ('COMPLETED', 'PENDING_PAYMENT') " +
           "ORDER BY ms.sessionDate DESC")
    List<MentoringSession> findCompletedSessionsWithDetailsByStudentId(@Param("studentId") Long studentId);

    @Query("SELECT l.user.username, COUNT(ms) FROM MentoringSession ms " +
           "JOIN ms.lecturer l " +
           "GROUP BY l.lecturerId " +
           "ORDER BY COUNT(ms) DESC")
    List<Object[]> getTopLecturers();

    // ===== Hướng 4: Truy vấn thống kê nâng cao cho Dashboard =====

    @Query("SELECT ms.status, COUNT(ms) FROM MentoringSession ms GROUP BY ms.status")
    List<Object[]> countSessionsByStatus();

    @Query("SELECT FUNCTION('MONTH', ms.sessionDate), COUNT(ms) FROM MentoringSession ms " +
           "WHERE FUNCTION('YEAR', ms.sessionDate) = FUNCTION('YEAR', CURRENT_DATE) " +
           "GROUP BY FUNCTION('MONTH', ms.sessionDate) " +
           "ORDER BY FUNCTION('MONTH', ms.sessionDate)")
    List<Object[]> countSessionsByMonth();

    @Query("SELECT l.department.deptName, COUNT(ms) FROM MentoringSession ms " +
           "JOIN ms.lecturer l " +
           "GROUP BY l.department.deptId " +
           "ORDER BY COUNT(ms) DESC")
    List<Object[]> countSessionsByDepartment();

    long countByStatus(SessionStatus status);

    long countByLecturer_User_UserIdAndStatus(Long userId, SessionStatus status);
}
