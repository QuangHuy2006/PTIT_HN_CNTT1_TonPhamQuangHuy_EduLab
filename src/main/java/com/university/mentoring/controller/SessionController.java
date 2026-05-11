package com.university.mentoring.controller;

import com.university.mentoring.dto.SessionRequest;
import com.university.mentoring.dto.SessionResponse;
import com.university.mentoring.service.MentoringService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import java.util.List;

@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final MentoringService mentoringService;

    /**
     * CORE-05: Đặt lịch cố vấn (chống xung đột thời gian + không đặt quá khứ).
     * POST /api/sessions
     */
    @PostMapping
    public ResponseEntity<SessionResponse> createSession(@Valid @RequestBody SessionRequest request) {
        SessionResponse response = mentoringService.createSession(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * CORE-09: Hủy lịch chủ động (giải phóng slot).
     * PUT /api/sessions/{id}/cancel
     */
    @PutMapping("/{id}/cancel")
    public ResponseEntity<SessionResponse> cancelSession(@PathVariable Long id) {
        SessionResponse response = mentoringService.cancelSession(id);
        return ResponseEntity.ok(response);
    }

    /**
     * CORE-07: Tra cứu lịch sử tư vấn (JOIN phức tạp).
     * GET /api/sessions/student/{studentId}/history
     */
    @GetMapping("/student/{studentId}/history")
    public ResponseEntity<?> getStudentHistory(
            @PathVariable Long studentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("sessionDate").descending());
        return ResponseEntity.ok(mentoringService.getPaginatedStudentHistory(studentId, pageable));
    }

    /**
     * Lấy danh sách lịch chờ xác nhận của giảng viên.
     * GET /api/sessions/lecturer/{lecturerId}/pending
     */
    @GetMapping("/lecturer/{userId}/pending")
    public ResponseEntity<?> getPendingSessions(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("sessionDate").ascending());
        return ResponseEntity.ok(mentoringService.getPaginatedPendingSessionsForLecturer(userId, pageable));
    }

    /**
     * Lấy danh sách lịch đã thanh toán/sắp diễn ra của sinh viên.
     * GET /api/sessions/student/{studentId}/active
     */
    @GetMapping("/student/{studentId}/active")
    public ResponseEntity<List<SessionResponse>> getActiveSessions(@PathVariable Long studentId) {
        List<SessionResponse> sessions = mentoringService.getActiveSessionsForStudent(studentId);
        return ResponseEntity.ok(sessions);
    }

    /**
     * Lấy thống kê cho giảng viên.
     * GET /api/sessions/lecturer/{userId}/stats
     */
    @GetMapping("/lecturer/{userId}/stats")
    public ResponseEntity<java.util.Map<String, Object>> getLecturerStats(@PathVariable Long userId) {
        java.util.Map<String, Object> stats = new java.util.HashMap<>();
        stats.put("pendingSessionCount", mentoringService.countPendingSessionsForLecturer(userId));
        return ResponseEntity.ok(stats);
    }
}
