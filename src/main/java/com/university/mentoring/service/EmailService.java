package com.university.mentoring.service;

import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;

    @Async
    public void sendBookingConfirmationAsync(String studentEmail, String studentName,
                                              String lecturerName, String departmentName,
                                              String sessionDate, String startTime, String endTime) {
        try {
            Thread.sleep(2000);

            String subject = "Xác nhận đặt lịch cố vấn thành công";
            String body = buildBookingEmailBody(studentName, lecturerName, departmentName,
                    sessionDate, startTime, endTime);

            log.info("========== ASYNC EMAIL SENT ==========");
            log.info("To: {}", studentEmail);
            log.info("Subject: {}", subject);
            log.info("Body:\n{}", body);
            log.info("Thread: {}", Thread.currentThread().getName());
            log.info("=======================================");

            // === Production Mode: Uncomment để gửi email thật ===
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(studentEmail);
            helper.setSubject(subject);
            helper.setText(body, true);
            helper.setFrom("noreply@mentoring-platform.edu.vn");
            mailSender.send(message);

        } catch (Exception e) {
            log.error("Failed to send booking confirmation email to {}: {}", studentEmail, e.getMessage());
        }
    }

    @Async
    public void sendPaymentConfirmationAsync(String email, String studentName,
                                              String transactionRef, String amount) {
        try {
            log.info("Preparing to send payment confirmation to: {}", email);
            
            String subject = "Xác nhận thanh toán thành công - " + transactionRef;
            String body = String.format("""
                <h3>Thanh toán thành công</h3>
                <p>Xin chào <strong>%s</strong>,</p>
                <p>Giao dịch của bạn với mã tham chiếu <strong>%s</strong> đã được xử lý thành công.</p>
                <p>Số tiền: <strong>%s VND</strong></p>
                <p>Cảm ơn bạn đã sử dụng dịch vụ của chúng tôi.</p>
                """, studentName, transactionRef, amount);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(email);
            helper.setSubject(subject);
            helper.setText(body, true);
            helper.setFrom("noreply@mentoring-platform.edu.vn");
            mailSender.send(message);

            log.info("Payment confirmation email sent successfully to {}", email);
        } catch (Exception e) {
            log.error("Failed to send payment email to {}: {}", email, e.getMessage());
        }
    }

    /**
     * Gửi hóa đơn thanh toán chính thức.
     */
    @Async
    public void sendInvoiceAsync(String email, String studentName, String transactionRef, 
                                 String amount, String sessionInfo, String date) {
        try {
            String subject = "Hóa đơn thanh toán - " + transactionRef;
            String body = buildInvoiceEmailBody(studentName, transactionRef, amount, sessionInfo, date);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(email);
            helper.setSubject(subject);
            helper.setText(body, true);
            helper.setFrom("billing@mentoring-platform.edu.vn");
            mailSender.send(message);

            log.info("Invoice sent successfully to {}", email);
        } catch (Exception e) {
            log.error("Failed to send invoice to {}: {}", email, e.getMessage());
        }
    }

    private String buildInvoiceEmailBody(String studentName, String transactionRef, 
                                          String amount, String sessionInfo, String date) {
        return String.format("""
            <html>
            <body style="font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; color: #333; line-height: 1.6;">
                <div style="max-width: 600px; margin: 0 auto; border: 1px solid #eee; padding: 20px; border-radius: 10px;">
                    <div style="text-align: center; border-bottom: 2px solid #007bff; padding-bottom: 10px; margin-bottom: 20px;">
                        <h1 style="color: #007bff; margin: 0;">HÓA ĐƠN THANH TOÁN</h1>
                        <p style="font-size: 14px; color: #777;">Smart Academic & Lab Support Platform</p>
                    </div>
                    
                    <p>Xin chào <strong>%s</strong>,</p>
                    <p>Cảm ơn bạn đã sử dụng dịch vụ của chúng tôi. Dưới đây là chi tiết hóa đơn cho giao dịch của bạn:</p>
                    
                    <div style="background-color: #f9f9f9; padding: 15px; border-radius: 5px; margin: 20px 0;">
                        <table style="width: 100%%; border-collapse: collapse;">
                            <tr>
                                <td style="padding: 5px 0;"><strong>Mã giao dịch:</strong></td>
                                <td style="text-align: right;">%s</td>
                            </tr>
                            <tr>
                                <td style="padding: 5px 0;"><strong>Ngày thanh toán:</strong></td>
                                <td style="text-align: right;">%s</td>
                            </tr>
                            <tr>
                                <td style="padding: 5px 0;"><strong>Dịch vụ:</strong></td>
                                <td style="text-align: right;">%s</td>
                            </tr>
                            <tr style="font-size: 18px; color: #007bff;">
                                <td style="padding: 15px 0 5px 0; border-top: 1px solid #ddd;"><strong>TỔNG TIỀN:</strong></td>
                                <td style="padding: 15px 0 5px 0; border-top: 1px solid #ddd; text-align: right;"><strong>%s VND</strong></td>
                            </tr>
                        </table>
                    </div>
                    
                    <p>Trạng thái: <span style="color: #28a745; font-weight: bold;">ĐÃ THANH TOÁN</span></p>
                    
                    <div style="margin-top: 30px; padding-top: 20px; border-top: 1px solid #eee; font-size: 12px; color: #999; text-align: center;">
                        <p>Đây là email tự động, vui lòng không phản hồi email này.</p>
                        <p>&copy; 2024 Smart Academic & Lab Support Platform. All rights reserved.</p>
                    </div>
                </div>
            </body>
            </html>
            """, studentName, transactionRef, date, sessionInfo, amount);
    }

    /**
     * Gửi email thông báo kết quả cố vấn.
     */
    @Async
    public void sendEvaluationResultAsync(String email, String studentName, String lecturerName, 
                                          String score, String comments) {
        try {
            Thread.sleep(1000);
            log.info("========== ASYNC EVALUATION EMAIL ==========");
            log.info("To: {}", email);
            log.info("Subject: Kết quả buổi cố vấn với GV {}", lecturerName);
            log.info("Content: Xin chào {}, điểm đánh giá của bạn là {}/5. Nhận xét: {}", 
                     studentName, score, comments);
            log.info("Thread: {}", Thread.currentThread().getName());
            log.info("==============================================");
        } catch (Exception e) {
            log.error("Failed to send evaluation email: {}", e.getMessage());
        }
    }

    @Async
    public void sendOverdueNotificationAsync(String email, String studentName, Long borrowId) {
        try {
            Thread.sleep(1000);

            log.info("========== ASYNC OVERDUE EMAIL ==========");
            log.info("To: {}", email);
            log.info("Subject: Cảnh báo - Phiếu mượn #{} đã quá hạn", borrowId);
            log.info("Content: Xin chào {}, phiếu mượn thiết bị #{} đã quá hạn trả. Vui lòng trả lại thiết bị.", 
                     studentName, borrowId);
            log.info("Thread: {}", Thread.currentThread().getName());
            log.info("==========================================");
        } catch (Exception e) {
            log.error("Failed to send overdue email: {}", e.getMessage());
        }
    }

    private String buildBookingEmailBody(String studentName, String lecturerName,
                                          String departmentName, String sessionDate,
                                          String startTime, String endTime) {
        return String.format("""
            <html>
            <body style="font-family: Arial, sans-serif;">
                <h2>Xác nhận đặt lịch cố vấn</h2>
                <p>Xin chào <strong>%s</strong>,</p>
                <p>Bạn đã đặt lịch cố vấn thành công với thông tin sau:</p>
                <table style="border-collapse: collapse; width: 100%%;">
                    <tr><td style="padding: 8px; border: 1px solid #ddd;"><strong>Giảng viên:</strong></td>
                        <td style="padding: 8px; border: 1px solid #ddd;">%s</td></tr>
                    <tr><td style="padding: 8px; border: 1px solid #ddd;"><strong>Khoa/Ngành:</strong></td>
                        <td style="padding: 8px; border: 1px solid #ddd;">%s</td></tr>
                    <tr><td style="padding: 8px; border: 1px solid #ddd;"><strong>Ngày:</strong></td>
                        <td style="padding: 8px; border: 1px solid #ddd;">%s</td></tr>
                    <tr><td style="padding: 8px; border: 1px solid #ddd;"><strong>Thời gian:</strong></td>
                        <td style="padding: 8px; border: 1px solid #ddd;">%s - %s</td></tr>
                </table>
                <p>Vui lòng đến đúng giờ. Nếu cần hủy lịch, hãy thực hiện trước 24 giờ.</p>
                <p>Trân trọng,<br/>Smart Academic & Lab Support Platform</p>
            </body>
            </html>
            """, studentName, lecturerName, departmentName, sessionDate, startTime, endTime);
    }
}
