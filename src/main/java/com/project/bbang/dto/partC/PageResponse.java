package com.project.bbang.dto.partC;

import java.util.List;

// 목록 + 페이지 정보 (관리자 목록 API 공통)
// Page를 그대로 JSON으로 내보내면 필요 없는 정보가 많고 형식도 바뀔 수 있어서 따로 만듦
public record PageResponse<T>(
        List<T> content,
        int page,           // 0부터 시작
        int size,
        long totalElements,
        int totalPages
) {
}
