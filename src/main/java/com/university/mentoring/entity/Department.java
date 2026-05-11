package com.university.mentoring.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "departments")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "dept_id")
    private Long deptId;

    @Column(name = "dept_name", nullable = false, unique = true, length = 100)
    private String deptName;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "specializations", columnDefinition = "TEXT")
    private String specializations; // Comma-separated list of specializations
}
