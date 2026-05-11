package com.university.mentoring.repository;

import com.university.mentoring.entity.BorrowingRecord;
import com.university.mentoring.enums.BorrowingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BorrowingRecordRepository extends JpaRepository<BorrowingRecord, Long> {

    Optional<BorrowingRecord> findBySession_SessionId(Long sessionId);

    List<BorrowingRecord> findByStatus(BorrowingStatus status);

    List<BorrowingRecord> findBySession_Student_UserId(Long studentId);

    @Query("SELECT br FROM BorrowingRecord br " +
           "LEFT JOIN FETCH br.borrowingDetails bd " +
           "LEFT JOIN FETCH bd.equipment " +
           "WHERE br.session.sessionId = :sessionId")
    Optional<BorrowingRecord> findBySessionIdWithDetails(@Param("sessionId") Long sessionId);

    List<BorrowingRecord> findByStatusAndBorrowDateBefore(BorrowingStatus status, java.time.LocalDateTime dateTime);

    List<BorrowingRecord> findByStatusIn(List<BorrowingStatus> statuses);

    Page<BorrowingRecord> findByStatus(BorrowingStatus status, Pageable pageable);

    Page<BorrowingRecord> findByStatusIn(List<BorrowingStatus> statuses, Pageable pageable);

    long countByStatus(BorrowingStatus status);
}
