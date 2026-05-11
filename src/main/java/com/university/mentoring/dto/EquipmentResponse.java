package com.university.mentoring.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class EquipmentResponse {
    private Long equipmentId;
    private String name;
    private String description;
    private String location;
    private Integer totalQuantity;
    private Integer availableQuantity;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
