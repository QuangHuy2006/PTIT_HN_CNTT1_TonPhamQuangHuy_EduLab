package com.university.mentoring.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BorrowingConfirmRequest {

    private Long recordId;
}
