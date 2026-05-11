package com.university.mentoring.dto;

import com.university.mentoring.enums.SessionStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@Builder
public class SessionResponse {
    private Long sessionId;
    private Long studentId;
    private String studentName;
    private String studentFullName;
    private String studentEmail;
    private Long lecturerId;
    private String lecturerName;
    private String departmentName;
    private LocalDate sessionDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private SessionStatus status;
    private String borrowingStatus; // PENDING, BORROWED, RETURNED, NONE
    private String topic;
    private Integer rating;
    private String evaluationNotes;
    private java.util.List<EvaluationResponse.BorrowedEquipmentItem> borrowedEquipments;
    private LocalDateTime createdAt;
}
