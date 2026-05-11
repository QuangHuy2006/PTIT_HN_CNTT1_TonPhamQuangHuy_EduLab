package com.university.mentoring.service;

import com.university.mentoring.dto.EvaluationRequest;
import com.university.mentoring.dto.EvaluationResponse;
import com.university.mentoring.entity.*;
import com.university.mentoring.enums.BorrowingStatus;
import com.university.mentoring.enums.SessionStatus;
import com.university.mentoring.exception.BusinessException;
import com.university.mentoring.exception.ResourceNotFoundException;
import com.university.mentoring.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * CORE-06: Đánh giá & Tính toàn vẹn dữ liệu (Transaction).
 *
 * Việc lưu hồ sơ tư vấn phải tác động đến nhiều bảng cùng lúc:
 * 1) Trạng thái lịch → "Đã hoàn thành"
 * 2) Bảng đánh giá được lưu
 * 3) Chi tiết phiếu mượn thiết bị được tạo
 *
 * Nếu một trong các thao tác thất bại → ROLLBACK toàn bộ.
 */
@Service
@RequiredArgsConstructor
public class EvaluationService {

    private final MentoringSessionRepository sessionRepository;
    private final AcademicEvaluationRepository evaluationRepository;
    private final BorrowingRecordRepository borrowingRecordRepository;
    private final BorrowingDetailRepository borrowingDetailRepository;
    private final EquipmentRepository equipmentRepository;
    private final EmailService emailService;

    @Transactional
    public EvaluationResponse completeSessionWithEvaluation(EvaluationRequest request) {
        MentoringSession session = sessionRepository.findById(request.getSessionId())
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + request.getSessionId()));

        if (session.getStatus() != SessionStatus.SCHEDULED) {
            throw new BusinessException("Session must be in SCHEDULED status to complete. Current: " + session.getStatus());
        }

        // Kiểm tra quyền sở hữu: Chỉ giảng viên được phân công mới được đánh giá
        Object principal = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof User) {
            User currentUser = (User) principal;
            if (!session.getLecturer().getUser().getUserId().equals(currentUser.getUserId())) {
                throw new BusinessException("You are not authorized to evaluate this session");
            }
        } else {
            // Fallback for cases where principal is just a string (should not happen with our JwtFilter)
            String currentUsername = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();
            if (!session.getLecturer().getUser().getUsername().equals(currentUsername)) {
                throw new BusinessException("You are not authorized to evaluate this session");
            }
        }

        session.setStatus(SessionStatus.PENDING_PAYMENT);
        sessionRepository.save(session);

        AcademicEvaluation evaluation = AcademicEvaluation.builder()
                .session(session)
                .rating(request.getCompetencyScore()) // Mapping score to rating
                .notes(request.getComments()) // Mapping comments to notes
                .build();
        evaluation = evaluationRepository.save(evaluation);

        // Hướng 3: Gửi email thông báo kết quả cố vấn
        emailService.sendEvaluationResultAsync(
            session.getStudent().getEmail(),
            session.getStudent().getUsername(),
            session.getLecturer().getUser().getUsername(),
            evaluation.getRating() != null ? evaluation.getRating().toString() : "0",
            evaluation.getNotes() != null ? evaluation.getNotes() : "No notes"
        );

        BorrowingRecord borrowingRecord = null;
        List<BorrowingDetail> details = new ArrayList<>();

        if (request.getEquipmentItems() != null && !request.getEquipmentItems().isEmpty()) {
            borrowingRecord = borrowingRecordRepository.findBySession_SessionId(session.getSessionId())
                    .orElseGet(() -> {
                        BorrowingRecord newRecord = BorrowingRecord.builder()
                                .session(session)
                                .status(BorrowingStatus.PENDING)
                                .borrowDate(java.time.LocalDateTime.now())
                                .borrowingDetails(new ArrayList<>())
                                .build();
                        return borrowingRecordRepository.save(newRecord);
                    });

            for (EvaluationRequest.EquipmentItem item : request.getEquipmentItems()) {
                Equipment equipment = equipmentRepository.findById(item.getEquipmentId())
                        .orElseThrow(() -> new ResourceNotFoundException("Equipment not found: " + item.getEquipmentId()));

                BorrowingDetail detail = BorrowingDetail.builder()
                        .borrowingRecord(borrowingRecord)
                        .equipment(equipment)
                        .quantity(item.getQuantity())
                        .build();
                details.add(borrowingDetailRepository.save(detail));
            }
        }

        return buildResponse(evaluation, session, details);
    }

    public EvaluationResponse getEvaluationBySessionId(Long sessionId) {
        AcademicEvaluation evaluation = evaluationRepository.findBySession_SessionId(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Evaluation not found for session: " + sessionId));

        MentoringSession session = evaluation.getSession();
        Optional<BorrowingRecord> recordOpt = borrowingRecordRepository.findBySessionIdWithDetails(sessionId);

        List<BorrowingDetail> details = recordOpt
                .map(BorrowingRecord::getBorrowingDetails)
                .orElse(Collections.emptyList());

        return buildResponse(evaluation, session, details);
    }

    private EvaluationResponse buildResponse(AcademicEvaluation eval, MentoringSession session, List<BorrowingDetail> details) {
        List<EvaluationResponse.BorrowedEquipmentItem> equipmentItems = details.stream()
                .map(d -> EvaluationResponse.BorrowedEquipmentItem.builder()
                        .equipmentId(d.getEquipment().getEquipmentId())
                        .name(d.getEquipment().getName())
                        .location(d.getEquipment().getLocation())
                        .quantity(d.getQuantity())
                        .build())
                .toList();

        return EvaluationResponse.builder()
                .evaluationId(eval.getEvaluationId())
                .sessionId(session.getSessionId())
                .lecturerName(session.getLecturer().getUser().getUsername())
                .departmentName(session.getLecturer().getDepartment().getDeptName())
                .rating(eval.getRating())
                .notes(eval.getNotes())
                .borrowedEquipments(equipmentItems)
                .createdAt(session.getCreatedAt())
                .build();
    }
}
