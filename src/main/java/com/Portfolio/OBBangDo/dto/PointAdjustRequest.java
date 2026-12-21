package com.Portfolio.OBBangDo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PointAdjustRequest(@NotNull Integer amount, @NotBlank String reason) {}
