package com.devteria.profile.entity;

public enum ApprovalStatus {
    DRAFT,          // Borrower chưa submit
    UNDER_REVIEW,   // Đang chờ admin duyệt (Camunda đang chạy)
    APPROVED,       // Admin đã duyệt
    REJECTED        // Admin từ chối, chờ borrower cập nhật lại
}