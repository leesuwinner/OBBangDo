package com.Portfolio.OBBangDo.dto;

import com.Portfolio.OBBangDo.entity.User;

import java.time.LocalDateTime;

public record AdminMemberResponse(
        Long id, String name, String email, String phone,
        String role, String status, int pointBalance,
        LocalDateTime createdAt
) {
    public static AdminMemberResponse from(User u) {
        return new AdminMemberResponse(u.getId(), u.getName(), u.getEmail(), u.getPhone(),
                u.getRole(), u.getStatus(), u.getPointBalance(), u.getCreatedAt());
    }
}
