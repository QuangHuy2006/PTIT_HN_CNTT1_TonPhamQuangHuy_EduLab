package com.university.mentoring.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "academic_evaluations")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AcademicEvaluation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "evaluation_id")
    private Long evaluationId;

    @OneToOne
    @JoinColumn(name = "session_id", referencedColumnName = "session_id", nullable = false, unique = true)
    private MentoringSession session;

    @Column(name = "evaluation_date")
    private LocalDate evaluationDate;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "rating")
    private Integer rating;
}
