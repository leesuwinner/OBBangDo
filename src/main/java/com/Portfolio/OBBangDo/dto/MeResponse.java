package com.Portfolio.OBBangDo.dto;

public record MeResponse(String name, String email, String phone,
                         boolean notifyEnabled, int pointBalance, String role) {}