package com.university.mentoring.controller;

import com.university.mentoring.dto.EvaluationRequest;
import com.university.mentoring.dto.EvaluationResponse;
import com.university.mentoring.service.EvaluationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/evaluations")
@RequiredArgsConstructor
public class EvaluationController {

    private final EvaluationService evaluationService;

    /**
     * CORE-06: GV hoàn thành tư vấn + đánh giá + chỉ định thiết bị (Transaction).
     * POST /api/evaluations
     */
    @PostMapping
    public ResponseEntity<EvaluationResponse> completeSession(@Valid @RequestBody EvaluationRequest request) {
        EvaluationResponse response = evaluationService.completeSessionWithEvaluation(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * CORE-07: Xem chi tiết đánh giá theo session.
     * GET /api/evaluations/session/{sessionId}
     */
    @GetMapping("/session/{sessionId}")
    public ResponseEntity<EvaluationResponse> getBySession(@PathVariable Long sessionId) {
        EvaluationResponse response = evaluationService.getEvaluationBySessionId(sessionId);
        return ResponseEntity.ok(response);
    }
}
