package com.university.mentoring.service;

import com.university.mentoring.dto.EvaluationResponse;
import com.university.mentoring.dto.SessionRequest;
import com.university.mentoring.dto.SessionResponse;
import com.university.mentoring.entity.*;
import com.university.mentoring.enums.SessionStatus;
import com.university.mentoring.exception.BusinessException;
import com.university.mentoring.exception.ConflictException;
import com.university.mentoring.exception.ResourceNotFoundException;
import com.university.mentoring.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MentoringService {

    private final MentoringSessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final LecturerRepository lecturerRepository;
    private final AcademicEvaluationRepository evaluationRepository;
    private final BorrowingRecordRepository borrowingRecordRepository;
    private final EquipmentService equipmentService;
    private final UserProfileRepository userProfileRepository;

    @Transactional
    public SessionResponse createSession(SessionRequest request) {
        // Validate student
        User student = userRepository.findById(request.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + request.getStudentId()));

        // Validate lecturer
        Lecturer lecturer = lecturerRepository.findById(request.getLecturerId())
                .orElseThrow(() -> new ResourceNotFoundException("Lecturer not found with ID: " + request.getLecturerId()));

        LocalDateTime sessionDateTime = LocalDateTime.of(request.getSessionDate(), request.getStartTime());
        if (sessionDateTime.isBefore(LocalDateTime.now())) {
            throw new BusinessException("Cannot book a session in the past. Requested: " + sessionDateTime);
        }

        // Validate 1-hour slot and 10 PM limit
        if (request.getEndTime().minusHours(1).isBefore(request.getStartTime()) || 
            request.getEndTime().minusHours(1).isAfter(request.getStartTime())) {
            throw new BusinessException("Each mentoring session must be exactly 1 hour long.");
        }
        if (request.getEndTime().isAfter(java.time.LocalTime.of(22, 0))) {
            throw new BusinessException("Sessions cannot end after 10:00 PM.");
        }

        java.util.Optional<MentoringSession> existingSession = sessionRepository.findByLecturer_LecturerIdAndSessionDateAndStartTime(
                request.getLecturerId(),
                request.getSessionDate(),
                request.getStartTime()
        );

        if (existingSession.isPresent()) {
            if (existingSession.get().getStatus() != SessionStatus.CANCELLED) {
                throw new ConflictException("Lecturer already has a session booked at "
                        + request.getSessionDate() + " " + request.getStartTime());
            }
            // If there is an existing CANCELLED session, we delete it to allow re-booking
            // the same slot while respecting the database unique constraint.
            sessionRepository.delete(existingSession.get());
            sessionRepository.flush();
        }

        MentoringSession session = MentoringSession.builder()
                .student(student)
                .lecturer(lecturer)
                .sessionDate(request.getSessionDate())
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .status(SessionStatus.SCHEDULED)
                .topic(request.getNotes())
                .build();

        session = sessionRepository.save(session);



        return mapToResponse(session);
    }

    @Transactional
    public SessionResponse cancelSession(Long sessionId) {
        MentoringSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found with ID: " + sessionId));

        if (session.getStatus() != SessionStatus.SCHEDULED) {
            throw new BusinessException("Can only cancel sessions with SCHEDULED status. Current: " + session.getStatus());
        }

        LocalDateTime sessionDateTime = LocalDateTime.of(session.getSessionDate(), session.getStartTime());
        if (LocalDateTime.now().plusHours(24).isAfter(sessionDateTime)) {
            throw new BusinessException("Cannot cancel session less than 24 hours before the scheduled time");
        }

        // Kiểm tra quyền sở hữu: Sinh viên chỉ được hủy lịch của chính mình
        String currentUsername = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();
        if (!session.getStudent().getUsername().equals(currentUsername)) {
            throw new BusinessException("You are not authorized to cancel this session");
        }

        session.setStatus(SessionStatus.CANCELLED);
        session = sessionRepository.save(session);

        return mapToResponse(session);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> getPendingSessionsForLecturer(Long userId) {
        // Lấy các lịch hẹn sắp tới (bao gồm cả chờ thanh toán và đã xác nhận)
        List<MentoringSession> sessions = sessionRepository.findByLecturer_User_UserIdAndStatusIn(
                userId, 
                java.util.Collections.singletonList(SessionStatus.SCHEDULED)
        );
        return sessions.stream().map(this::mapToResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<SessionResponse> getPaginatedPendingSessionsForLecturer(Long userId, Pageable pageable) {
        return sessionRepository.findByLecturer_User_UserIdAndStatusIn(
                userId, 
                java.util.Collections.singletonList(SessionStatus.SCHEDULED),
                pageable
        ).map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> getStudentHistory(Long studentId) {
        List<MentoringSession> sessions = sessionRepository
                .findCompletedSessionsWithDetailsByStudentId(studentId);

        return sessions.stream().map(this::mapToResponse).toList();
    }

    @Transactional(readOnly = true)
    public Page<SessionResponse> getPaginatedStudentHistory(Long studentId, Pageable pageable) {
        return sessionRepository.findCompletedSessionsWithDetailsByStudentId(studentId, pageable)
                .map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> getActiveSessionsForStudent(Long studentId) {
        List<MentoringSession> sessions = sessionRepository
                .findByStudent_UserIdAndStatusIn(studentId, java.util.Arrays.asList(SessionStatus.SCHEDULED, SessionStatus.PENDING_PAYMENT));
        return sessions.stream().map(this::mapToResponse).toList();
    }

    @Transactional(readOnly = true)
    public long countPendingSessionsForLecturer(Long userId) {
        return sessionRepository.countByLecturer_User_UserIdAndStatus(userId, SessionStatus.SCHEDULED);
    }

    private SessionResponse mapToResponse(MentoringSession session) {
        AcademicEvaluation eval = null;
        if (session.getStatus() == SessionStatus.COMPLETED || session.getStatus() == SessionStatus.PENDING_PAYMENT) {
            eval = evaluationRepository.findBySession_SessionId(session.getSessionId()).orElse(null);
        }

        BorrowingRecord borrowRecord = borrowingRecordRepository.findBySessionIdWithDetails(session.getSessionId()).orElse(null);
        
        List<EvaluationResponse.BorrowedEquipmentItem> equipmentItems = borrowRecord != null ? 
                borrowRecord.getBorrowingDetails().stream()
                        .map(d -> EvaluationResponse.BorrowedEquipmentItem.builder()
                                .equipmentId(d.getEquipment().getEquipmentId())
                                .name(d.getEquipment().getName())
                                .location(d.getEquipment().getLocation())
                                .quantity(d.getQuantity())
                                .build())
                        .toList() : null;
        
        String borrowingStatus = borrowRecord != null ? borrowRecord.getStatus().toString() : "NONE";

        UserProfile studentProfile = userProfileRepository.findByUser_UserId(session.getStudent().getUserId()).orElse(null);

        return SessionResponse.builder()
                .sessionId(session.getSessionId())
                .studentId(session.getStudent().getUserId())
                .studentName(session.getStudent().getUsername())
                .studentFullName(studentProfile != null ? studentProfile.getFullName() : "N/A")
                .studentEmail(session.getStudent().getEmail())
                .lecturerId(session.getLecturer().getLecturerId())
                .lecturerName(session.getLecturer().getUser().getUsername())
                .departmentName(session.getLecturer().getDepartment().getDeptName())
                .sessionDate(session.getSessionDate())
                .startTime(session.getStartTime())
                .endTime(session.getEndTime())
                .status(session.getStatus())
                .borrowingStatus(borrowingStatus)
                .topic(session.getTopic())
                .rating(eval != null ? eval.getRating() : null)
                .evaluationNotes(eval != null ? eval.getNotes() : null)
                .borrowedEquipments(equipmentItems)
                .createdAt(session.getCreatedAt())
                .build();
    }
}
