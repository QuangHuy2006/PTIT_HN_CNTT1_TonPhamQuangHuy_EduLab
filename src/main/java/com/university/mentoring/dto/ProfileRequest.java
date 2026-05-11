package com.university.mentoring.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class ProfileRequest {
    private String fullName;
    private String email;
    private String phone;
    private LocalDate dateOfBirth;
    private String address;
}
