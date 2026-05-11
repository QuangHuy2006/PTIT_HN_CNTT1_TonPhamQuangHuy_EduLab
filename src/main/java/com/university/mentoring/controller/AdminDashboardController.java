package com.university.mentoring.controller;

import com.university.mentoring.repository.BorrowingDetailRepository;
import com.university.mentoring.repository.MentoringSessionRepository;
import com.university.mentoring.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final MentoringSessionRepository sessionRepository;
    private final BorrowingDetailRepository borrowingDetailRepository;
    private final PaymentRepository paymentRepository;
    private final com.university.mentoring.repository.BorrowingRecordRepository borrowingRecordRepository;

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();

        // Pending counts
        stats.put("pendingSessionCount", sessionRepository.countByStatus(com.university.mentoring.enums.SessionStatus.PENDING_PAYMENT));
        stats.put("pendingBorrowingCount", borrowingRecordRepository.countByStatus(com.university.mentoring.enums.BorrowingStatus.PENDING));

        // 1. Top Lecturers
        List<Map<String, Object>> topLecturers = sessionRepository.getTopLecturers().stream()
                .limit(5)
                .map(obj -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("name", obj[0]);
                    m.put("count", obj[1]);
                    return m;
                })
                .collect(Collectors.toList());

        // 2. Most Borrowed Equipment
        List<Map<String, Object>> topEquipments = borrowingDetailRepository.getMostBorrowedEquipment().stream()
                .limit(5)
                .map(obj -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("name", obj[0]);
                    m.put("totalBorrowed", obj[1]);
                    return m;
                })
                .collect(Collectors.toList());

        // 3. Sessions by Status (HƯỚNG 4: SQL Group By)
        Map<String, Long> statusCounts = sessionRepository.countSessionsByStatus().stream()
                .collect(Collectors.toMap(obj -> obj[0].toString(), obj -> (Long) obj[1]));

        // 4. Sessions by Department (HƯỚNG 4: SQL Join + Group By)
        Map<String, Long> deptCounts = sessionRepository.countSessionsByDepartment().stream()
                .collect(Collectors.toMap(obj -> obj[0].toString(), obj -> (Long) obj[1]));

        // 5. Revenue Stats (HƯỚNG 1 & 4)
        stats.put("totalRevenue", paymentRepository.getTotalRevenue());
        stats.put("totalSuccessfulPayments", paymentRepository.countSuccessfulPayments());

        stats.put("topLecturers", topLecturers);
        stats.put("topEquipments", topEquipments);
        stats.put("statusCounts", statusCounts);
        stats.put("deptCounts", deptCounts);
        
        return ResponseEntity.ok(stats);
    }
}
