package com.project.bbang.dto.partD;

import jakarta.validation.constraints.NotBlank;

public record PickupTokenVerifyRequest(@NotBlank(message = "픽업 토큰은 필수입니다.") String token) {
}
