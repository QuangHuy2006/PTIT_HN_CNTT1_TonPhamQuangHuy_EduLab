package com.university.mentoring.service;

import com.university.mentoring.entity.MentoringSession;
import com.university.mentoring.entity.Payment;
import com.university.mentoring.entity.User;
import com.university.mentoring.enums.PaymentStatus;
import com.university.mentoring.enums.SessionStatus;
import com.university.mentoring.exception.BusinessException;
import com.university.mentoring.exception.ResourceNotFoundException;
import com.university.mentoring.repository.MentoringSessionRepository;
import com.university.mentoring.repository.PaymentLogRepository;
import com.university.mentoring.repository.PaymentRepository;
import com.university.mentoring.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Hướng 1: Tích hợp Cổng thanh toán mô phỏng (VNPay Sandbox).
 *
 * Luồng: Sinh viên đặt lịch → Trạng thái PENDING_PAYMENT → Thanh toán (mô phỏng)
 *         → Callback thành công → Trạng thái SCHEDULED
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final MentoringSessionRepository sessionRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PaymentLogRepository paymentLogRepository;

    @Value("${app.payment.bank.id}")
    private String bankId;

    @Value("${app.payment.bank.account-no}")
    private String accountNo;

    @Value("${app.payment.bank.account-name}")
    private String accountName;

    @Value("${app.payment.bank.template}")
    private String template;

    /**
     * Bước 1: Tạo yêu cầu thanh toán khi sinh viên đặt lịch.
     * Trả về thông tin để frontend redirect đến trang thanh toán mô phỏng.
     */
    @Transactional
    public Map<String, Object> createPaymentRequest(Long sessionId, Long userId) {
        MentoringSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Session not found: " + sessionId));

        if (session.getStatus() != SessionStatus.PENDING_PAYMENT) {
            throw new BusinessException("Session is not in PENDING_PAYMENT status. Current: " + session.getStatus());
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        BigDecimal amount = new BigDecimal("36000");
        String transactionRef = "VNP" + System.currentTimeMillis() + "_" + sessionId;

        Payment payment = Payment.builder()
                .session(session)
                .user(user)
                .amount(amount)
                .transactionRef(transactionRef)
                .status(PaymentStatus.PENDING)
                .paymentMethod("VNPAY_SANDBOX")
                .description("Phí tư vấn - Session #" + sessionId)
                .build();
        payment = paymentRepository.save(payment);

        // Log payment creation
        savePaymentLog(payment, "CREATED", "Khởi tạo yêu cầu thanh toán cho session #" + sessionId);

        // Trả về thông tin thanh toán để frontend hiển thị
        Map<String, Object> response = new HashMap<>();
        response.put("paymentId", payment.getPaymentId());
        response.put("transactionRef", transactionRef);
        response.put("amount", amount);
        response.put("sessionId", sessionId);
        
        // Generate VietQR URL
        String description = "MENTOR" + sessionId;
        String encodedDescription = URLEncoder.encode(description, StandardCharsets.UTF_8).replace("+", "%20");
        String encodedAccountName = URLEncoder.encode(accountName, StandardCharsets.UTF_8).replace("+", "%20");
        
        String qrUrl = String.format("https://img.vietqr.io/image/%s-%s-%s.png?amount=%s&addInfo=%s&accountName=%s",
                bankId, accountNo, template, amount.toPlainString(), 
                encodedDescription, encodedAccountName);
        
        response.put("qrUrl", qrUrl);
        response.put("bankId", bankId);
        response.put("accountNo", accountNo);
        response.put("accountName", accountName);
        response.put("paymentUrl", "/api/payment/mock-gateway?ref=" + transactionRef);
        response.put("message", "Payment request created. Scan the QR code to pay.");
        return response;
    }

    /**
     * Bước 2: Xử lý Callback từ cổng thanh toán (mô phỏng VNPay).
     * Trong thực tế, đây là Webhook endpoint mà VNPay gọi về.
     */
    @Transactional
    public Map<String, Object> processPaymentCallback(String transactionRef, String responseCode) {
        Payment payment = paymentRepository.findByTransactionRef(transactionRef)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + transactionRef));

        if (payment.getStatus() != PaymentStatus.PENDING) {
            throw new BusinessException("Payment already processed: " + payment.getStatus());
        }

        MentoringSession session = payment.getSession();
        Map<String, Object> result = new HashMap<>();

        if ("00".equals(responseCode)) {
            // Thanh toán thành công
            payment.setStatus(PaymentStatus.SUCCESS);
            session.setStatus(SessionStatus.COMPLETED);
            sessionRepository.save(session);
            paymentRepository.save(payment);

            // Gửi email xác nhận thanh toán (Async - Hướng 3)
            emailService.sendPaymentConfirmationAsync(
                    payment.getUser().getEmail(),
                    payment.getUser().getUsername(),
                    transactionRef,
                    payment.getAmount().toString()
            );

            // Gửi hóa đơn (Invoice)
            emailService.sendInvoiceAsync(
                    payment.getUser().getEmail(),
                    payment.getUser().getUsername(),
                    transactionRef,
                    payment.getAmount().toString(),
                    payment.getDescription(),
                    java.time.LocalDateTime.now().toString()
            );

            // Log success
            savePaymentLog(payment, "SUCCESS", "Thanh toán thành công qua " + payment.getPaymentMethod());

            result.put("status", "SUCCESS");
            result.put("message", "Thanh toán thành công! Lịch hẹn đã được xác nhận.");
            result.put("sessionId", session.getSessionId());
            log.info("Payment SUCCESS: {} for session {}", transactionRef, session.getSessionId());
        } else {
            // Thanh toán thất bại
            payment.setStatus(PaymentStatus.FAILED);
            session.setStatus(SessionStatus.CANCELLED);
            sessionRepository.save(session);
            paymentRepository.save(payment);

            // Log failure
            savePaymentLog(payment, "FAILED", "Thanh toán thất bại. Mã phản hồi: " + responseCode);

            result.put("status", "FAILED");
            result.put("message", "Thanh toán thất bại. Lịch hẹn đã bị hủy.");
            log.warn("Payment FAILED: {} with code {}", transactionRef, responseCode);
        }

        return result;
    }

    /**
     * Mô phỏng cổng thanh toán VNPay Sandbox.
     * Tự động trả về thành công (responseCode = "00").
     */
    public Map<String, Object> simulateGateway(String transactionRef) {
        Payment payment = paymentRepository.findByTransactionRef(transactionRef)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + transactionRef));

        Map<String, Object> gatewayInfo = new HashMap<>();
        gatewayInfo.put("transactionRef", transactionRef);
        gatewayInfo.put("amount", payment.getAmount());
        gatewayInfo.put("description", payment.getDescription());
        gatewayInfo.put("studentName", payment.getUser().getUsername());
        gatewayInfo.put("status", "PENDING");
        gatewayInfo.put("callbackUrl", "/api/payment/callback?ref=" + transactionRef + "&responseCode=00");
        return gatewayInfo;
    }

    /**
     * Lấy lịch sử thanh toán của user.
     */
    public List<Map<String, Object>> getUserPayments(Long userId) {
        return paymentRepository.findByUser_UserId(userId).stream()
                .map(p -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("paymentId", p.getPaymentId());
                    m.put("sessionId", p.getSession().getSessionId());
                    m.put("amount", p.getAmount());
                    m.put("status", p.getStatus());
                    m.put("transactionRef", p.getTransactionRef());
                    m.put("createdAt", p.getCreatedAt());
                    return m;
                }).toList();
    }

    /**
     * Helper to save payment log.
     */
    private void savePaymentLog(Payment payment, String action, String message) {
        try {
            com.university.mentoring.entity.PaymentLog paymentLog = com.university.mentoring.entity.PaymentLog.builder()
                    .payment(payment)
                    .action(action)
                    .message(message)
                    .build();
            paymentLogRepository.save(paymentLog);
        } catch (Exception e) {
            log.error("Failed to save payment log: {}", e.getMessage());
        }
    }
}
