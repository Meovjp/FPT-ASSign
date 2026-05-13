package com.devteria.profile.service;

import com.devteria.profile.entity.BorrowerProfile;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from:no-reply@example.com}")
    private String from;

    public void sendPasswordResetEmail(String to, String resetLink) {
        String subject = "Reset your password";
        String text =
                """
				We received a request to reset your password.

				Click the link below to set a new password:
				%s

				If you did not request this, ignore this email.
				"""
                        .formatted(resetLink);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);

        mailSender.send(message);
    }

    public void sendProfileApprovalEmail(String to, BorrowerProfile profile, Double interestRate) {
        String subject = "✅ Hồ sơ vay vốn của bạn đã được phê duyệt!";
        String text = """
            Chào %s,
            
            Hồ sơ vay vốn của bạn đã được phê duyệt thành công!
            
            ─────────────────────────────────────
            📊 Kết quả đánh giá:
              • Hạng rủi ro   : %s
              • Điểm tín dụng : %d
              • Lãi suất      : %.2f%%/năm
            ─────────────────────────────────────
            
            Bạn hiện có thể tạo yêu cầu vay vốn trong hệ thống.
            
            Trân trọng,
            Đội ngũ P2P Lending
            """.formatted(
                profile.getFullName() != null ? profile.getFullName() : "bạn",
                profile.getRiskCategory() != null ? profile.getRiskCategory() : "N/A",
                profile.getRiskScore() != null ? profile.getRiskScore() : 0,
                interestRate != null ? interestRate : 0.0
        );

        sendEmail(to, subject, text);
    }


    public void sendProfileRejectionEmail(String to, BorrowerProfile profile, String rejectionReason) {
        String subject = "❌ Hồ sơ vay vốn cần cập nhật";
        String text = """
            Chào %s,
            
            Hồ sơ vay vốn của bạn chưa được phê duyệt.
            
            ─────────────────────────────────────
            ❗ Lý do từ chối:
              %s
            
            📈 Điểm tín dụng hiện tại: %d (Hạng %s)
            📌 Số lần bị từ chối: %d
            ─────────────────────────────────────
            
            Bạn có thể cập nhật lại thông tin hồ sơ và gửi lại yêu cầu duyệt.
            Hệ thống sẽ tự động đưa hồ sơ vào hàng chờ xét duyệt sau khi bạn cập nhật.
            
            Trân trọng,
            Đội ngũ P2P Lending
            """.formatted(
                profile.getFullName() != null ? profile.getFullName() : "bạn",
                rejectionReason != null ? rejectionReason : "Không đáp ứng tiêu chí tín dụng",
                profile.getRiskScore() != null ? profile.getRiskScore() : 0,
                profile.getRiskCategory() != null ? profile.getRiskCategory() : "N/A",
                profile.getRejectionCount() != null ? profile.getRejectionCount() : 0
        );

        sendEmail(to, subject, text);
    }

    private void sendEmail(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }



}
