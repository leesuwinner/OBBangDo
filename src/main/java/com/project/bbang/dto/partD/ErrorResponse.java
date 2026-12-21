package com.project.bbang.dto.partD;

public record ErrorResponse(
        int status,
        String error,
        String message
) {

}
