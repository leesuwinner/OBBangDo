package com.Portfolio.OBBangDo.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateMeRequest(
        @NotBlank String phone,
        boolean notifyEnabled
) {}