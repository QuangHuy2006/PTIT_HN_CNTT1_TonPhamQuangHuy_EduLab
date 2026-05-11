package com.university.mentoring.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

@Data
public class EvaluationRequest {

    private Long sessionId;

    private Integer competencyScore;

    @Size(max = 2000)
    private String comments;

    // Danh sách thiết bị cần cấp cho sinh viên (CORE-06)
    private List<EquipmentItem> equipmentItems;

    @Data
    public static class EquipmentItem {
        private Long equipmentId;
        private Integer quantity;
    }
}
