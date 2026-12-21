package com.project.bbang.validator.partD;

import com.Portfolio.OBBangDo.entity.User;
import com.project.bbang.exception.partD.ForbiddenException;
import com.project.bbang.exception.partD.UnauthorizedException;
import com.Portfolio.OBBangDo.repository.UserRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class OrderAccessValidator {
    private final UserRepository userRepository;

    public void validateLogin(Long loginUserId) {
        if (loginUserId == null) {
            throw new UnauthorizedException("로그인이 필요합니다.");
        }
        if (!userRepository.existsById(loginUserId)) {
            throw new UnauthorizedException("유효하지 않은 로그인 사용자입니다.");
        }
    }

    public void validateOrderOwner(Long loginUserId, Long orderUserId) {
        //로그인 검증
        validateLogin(loginUserId);

        if (!loginUserId.equals(orderUserId)) {
            throw new ForbiddenException("본인의 주문만 접근할 수 있습니다.");
        }
    }

    public void validateAdmin(Long loginUserId) {
        // 로그인 여부 검증 (사용자 존재 여부는 아래 조회에서 함께 확인)
        if (loginUserId == null) {
            throw new UnauthorizedException("로그인이 필요합니다.");
        }

        // 로그인 사용자 조회
        User user = userRepository.findById(loginUserId)
                .orElseThrow(
                        () -> new UnauthorizedException("유효하지 않은 로그인 사용자입니다.")
                );

        // 관리자 권한 검증
        if (!"ADMIN".equals(user.getRole())) {
            throw new ForbiddenException("관리자 권한이 필요합니다.");
        }
    }
}
