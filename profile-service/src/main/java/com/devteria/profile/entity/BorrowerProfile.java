package com.devteria.profile.entity;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
@Entity
@Table(name = "borrower_profiles")
public class BorrowerProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String id;

    @Column(unique = true, nullable = false)
    String userId;

    String fullName;

    @Column(precision = 15, scale = 2)
    BigDecimal monthlyIncome;

    Double dtiRatio; // Debt-to-income ratio (vd: 0.3 = 30%)

    // === Kết quả hệ thống tự tính ===
    Integer riskScore;
    String riskCategory; // A, B, C

    // === Admin gán sau khi approve ===
    Double interestRate;

    // === Trạng thái duyệt ===
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    ApprovalStatus status = ApprovalStatus.DRAFT;

    String rejectionReason;
    Integer rejectionCount; // Số lần bị từ chối

    // === Camunda process tracking ===
    String processInstanceId; // ID process Camunda đang chạy

    @Column(updatable = false)
    LocalDateTime createdAt;

    LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (rejectionCount == null) rejectionCount = 0;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}