package com.Portfolio.OBBangDo.service;

import com.Portfolio.OBBangDo.dto.PointHistoryResponse;
import com.Portfolio.OBBangDo.entity.PointHistory;
import com.Portfolio.OBBangDo.entity.User;
import com.Portfolio.OBBangDo.exception.ApiException;
import com.Portfolio.OBBangDo.repository.PointHistoryRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PointService {
    private final UserService userService;
    private final PointHistoryRepository pointHistoryRepository;

    public PointService(UserService userService, PointHistoryRepository pointHistoryRepository) {
        this.userService = userService;
        this.pointHistoryRepository = pointHistoryRepository;
    }

    @Transactional
    public User adjust(Long userId, int amount, String reason) {
        if (amount == 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "POINT_INVALID", "0이 아닌 포인트를 입력해 주세요");
        }
        User user = userService.findById(userId);
        if (user.getPointBalance() + amount < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "POINT_NOT_ENOUGH", "잔액은 0 P 이상이어야 합니다");
        }
        user.addPoint(amount);
        pointHistoryRepository.save(PointHistory.adjust(userId, amount, user.getPointBalance(), reason));
        return user;
    }

    public List<PointHistoryResponse> findHistory(Long userId) {
        userService.findById(userId);                                           // 없는 회원이면 404
        return pointHistoryRepository.findByUserIdOrderByIdDesc(userId)
                .stream().map(PointHistoryResponse::from).toList();
    }

    // [C] 결제 시 포인트 사용
    @Transactional
    public void use(Long userId, Long orderId, int amount) {
        if (amount <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "POINT_INVALID", "사용할 포인트는 1 P 이상이어야 합니다");
        }
        if (pointHistoryRepository.findByOrderIdAndType(orderId, "USE").isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "POINT_ALREADY_USED", "이미 포인트를 사용한 주문입니다");
        }
        User user = userService.findById(userId);
        if (user.getPointBalance() < amount) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "POINT_NOT_ENOUGH", "포인트 잔액이 부족합니다");
        }
        user.addPoint(-amount);
        pointHistoryRepository.save(PointHistory.use(userId, orderId, amount, user.getPointBalance()));
    }

    // [C] 결제 시 적립 예정
    @Transactional
    public void earnPending(Long userId, Long orderId, int amount) {
        if (amount <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "POINT_INVALID", "적립 포인트는 1 P 이상이어야 합니다");
        }
        if (pointHistoryRepository.findByOrderIdAndType(orderId, "EARN").isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "POINT_ALREADY_EARNED", "이미 적립 예정이 있는 주문입니다");
        }
        userService.findById(userId);                                           // 없는 회원이면 404
        pointHistoryRepository.save(PointHistory.earnPending(userId, orderId, amount));
    }

    // [D] 픽업 완료 시 적립 확정
    @Transactional
    public void confirmEarn(Long orderId) {
        PointHistory earn = pointHistoryRepository.findByOrderIdAndType(orderId, "EARN")
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "POINT_NOT_FOUND", "적립 예정 내역이 없습니다"));
        if (!"PENDING".equals(earn.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "POINT_NOT_PENDING", "적립 예정 상태가 아닙니다");
        }
        User user = userService.findById(earn.getUserId());
        user.addPoint(earn.getAmount());
        earn.confirm(user.getPointBalance());
    }

    // [C·D] 주문 취소 시: 적립 예정 취소 + 사용 포인트 복원
    @Transactional
    public void cancelOrder(Long orderId) {
        PointHistory earn = pointHistoryRepository.findByOrderIdAndType(orderId, "EARN").orElse(null);
        PointHistory used = pointHistoryRepository.findByOrderIdAndType(orderId, "USE").orElse(null);

        if (earn != null && "CONFIRMED".equals(earn.getStatus())) {             // 픽업 끝난 주문은 취소 불가
            throw new ApiException(HttpStatus.CONFLICT, "POINT_ALREADY_CONFIRMED", "픽업 완료된 주문은 취소할 수 없습니다");
        }
        if (earn != null && "PENDING".equals(earn.getStatus())) {
            earn.cancel();
        }
        if (used != null && "CONFIRMED".equals(used.getStatus())) {             // 아직 복원 안 했을 때만
            User user = userService.findById(used.getUserId());
            user.addPoint(-used.getAmount());                                   // -500 → +500
            used.cancel();                                                      // 두 번 복원 방지
            pointHistoryRepository.save(PointHistory.restore(used, user.getPointBalance()));
        }
    }
}