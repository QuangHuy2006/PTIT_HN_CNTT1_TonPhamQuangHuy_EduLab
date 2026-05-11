package com.university.mentoring.dto;

import com.university.mentoring.enums.BorrowingStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class BorrowingResponse {
    private Long borrowId;
    private Long sessionId;
    private String studentName;
    private LocalDateTime borrowDate;
    private LocalDateTime returnedDate;
    private BorrowingStatus status;
    private String issuedByName;
    private List<BorrowingDetailResponse> details;

    @Data
    @Builder
    public static class BorrowingDetailResponse {
        private Long detailId;
        private Long equipmentId;
        private String equipmentName;
        private Integer quantity;
        private Integer returnedQuantity;
    }
}
