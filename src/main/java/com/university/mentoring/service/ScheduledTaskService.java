package com.university.mentoring.service;

import com.university.mentoring.entity.BorrowingRecord;
import com.university.mentoring.enums.BorrowingStatus;
import com.university.mentoring.repository.BorrowingRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ScheduledTaskService {

    private final BorrowingRecordRepository borrowingRepository;
    private final EmailService emailService;

    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void checkOverdueBorrowings() {
        log.info("Running scheduled task: Check overdue borrowings");
        
        LocalDateTime overdueThreshold = LocalDateTime.now().minusDays(7);
        List<BorrowingRecord> overdueRecords = borrowingRepository.findByStatusAndBorrowDateBefore(
                BorrowingStatus.BORROWED, overdueThreshold);

        for (BorrowingRecord record : overdueRecords) {
            record.setStatus(BorrowingStatus.LATE);
            borrowingRepository.save(record);
            
            // Hướng 3: Gửi email cảnh báo bất đồng bộ
            emailService.sendOverdueNotificationAsync(
                record.getSession().getStudent().getEmail(),
                record.getSession().getStudent().getUsername(),
                record.getBorrowId()
            );
            
            log.warn("Marked borrowing ID {} as LATE and sent email notification", record.getBorrowId());
        }
    }
}
