package com.university.mentoring.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class SessionRequest {

    private Long studentId;

    private Long lecturerId;

    private LocalDate sessionDate;

    private LocalTime startTime;

    private LocalTime endTime;

    private String notes;

}
