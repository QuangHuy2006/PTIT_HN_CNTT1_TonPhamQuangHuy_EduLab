package com.university.mentoring.controller;

import com.university.mentoring.entity.User;
import com.university.mentoring.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/create")
    public ResponseEntity<Map<String, Object>> createPayment(@RequestBody Map<String, Long> request,
                                                              @AuthenticationPrincipal User user) {
        Long sessionId = request.get("sessionId");
        return ResponseEntity.ok(paymentService.createPaymentRequest(sessionId, user.getUserId()));
    }

    @GetMapping("/callback")
    public ResponseEntity<Map<String, Object>> callback(@RequestParam String ref, 
                                                         @RequestParam String responseCode) {
        return ResponseEntity.ok(paymentService.processPaymentCallback(ref, responseCode));
    }

    @GetMapping("/mock-gateway")
    public ResponseEntity<Map<String, Object>> mockGateway(@RequestParam String ref) {
        return ResponseEntity.ok(paymentService.simulateGateway(ref));
    }

    @GetMapping("/history")
    public ResponseEntity<List<Map<String, Object>>> getHistory(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(paymentService.getUserPayments(user.getUserId()));
    }
}
