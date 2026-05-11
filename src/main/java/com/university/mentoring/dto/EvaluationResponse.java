package com.university.mentoring.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class EvaluationResponse {
    private Long evaluationId;
    private Long sessionId;
    private String lecturerName;
    private String departmentName;
    private Integer rating;
    private String notes;
    private List<BorrowedEquipmentItem> borrowedEquipments;
    private LocalDateTime createdAt;

    @Data
    @Builder
    public static class BorrowedEquipmentItem {
        private Long equipmentId;
        private String name;
        private String location;
        private Integer quantity;
    }
}
