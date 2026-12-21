package com.project.bbang.exception;

import com.project.bbang.exception.partD.UnauthorizedException;

import com.project.bbang.exception.partD.ForbiddenException;

import com.project.bbang.exception.partD.PickupTokenExpiredException;

import com.project.bbang.exception.partD.PickupTokenAlreadyUsedException;

import com.project.bbang.exception.partD.PickupTokenNotFoundException;

import com.project.bbang.exception.partD.DeliveryRoundNotFoundException;

import com.project.bbang.exception.partD.InvalidOrderStatusException;

import com.project.bbang.exception.partD.OrderNotFoundException;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.dao.CannotAcquireLockException;

import com.project.bbang.dto.partD.ErrorResponse;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;



// 임시 예외 처리: 서비스가 던진 예외를 알아보기 쉬운 상태 코드 + 메시지로 바꿔 줌
// 이게 없으면 전부 500 에러로 나가고 메시지도 안 보여서 테스트하기 어려움
// C+D 공통 예외 처리. B 통합 시 하나의 공통 Advice로 정리할 것.
// [B 합치기] C·D 컨트롤러(com.project.bbang)에서 난 예외만 여기서 먼저 처리.
// B의 GlobalExceptionHandler에 Exception 전체를 잡는 메서드가 있어서, 순서를 안 정하면 C·D 404/409가 500으로 바뀔 수 있음
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "com.project.bbang")
public class TempExceptionHandler {

    // [A 합치기] A 컨트롤러가 던지는 ResponseStatusException(404 회차 없음, 409 이미 마감 등)을 그 상태 코드 그대로 돌려줌
    // 이게 없으면 B의 GlobalExceptionHandler(Exception 전체)가 잡아서 500으로 바뀜
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> responseStatus(ResponseStatusException e) {
        return buildErrorResponse(HttpStatus.valueOf(e.getStatusCode().value()), e.getReason());
    }

    // 잘못된 요청 (없는 상품·주문, 잘못된 값 등) → 400
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> badRequest(IllegalArgumentException e) {
        return buildErrorResponse(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    // 지금 상태에서는 할 수 없는 요청 (품절, 취소 불가 상태 등) → 409
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> conflict(IllegalStateException e) {
        return buildErrorResponse(HttpStatus.CONFLICT, e.getMessage());
    }

    // @Valid 검사 실패 (@NotNull, @Min 등) → 400 + 첫 번째 메시지
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> invalid(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().isEmpty()
                ? "요청 값이 올바르지 않습니다."
                : e.getBindingResult().getFieldErrors().get(0).getDefaultMessage();
        return buildErrorResponse(HttpStatus.BAD_REQUEST, message);
    }

    @ExceptionHandler(OrderNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleOrderNotFound(OrderNotFoundException e) {
        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                e.getMessage()
        );
    }

    @ExceptionHandler(InvalidOrderStatusException.class)
    public ResponseEntity<ErrorResponse> handleInvalidOrderStatus(InvalidOrderStatusException e) {
        return buildErrorResponse(
                HttpStatus.CONFLICT,
                e.getMessage()
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMessageNotReadable(HttpMessageNotReadableException e) {
        return buildErrorResponse(
                HttpStatus.BAD_REQUEST,
                "요청 데이터의 형식 또는 값이 올바르지 않습니다."
        );
    }

    @ExceptionHandler(DeliveryRoundNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleDeliveryRoundNotFound(DeliveryRoundNotFoundException e) {
        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                e.getMessage()
        );
    }

    @ExceptionHandler(PickupTokenNotFoundException.class)
    public ResponseEntity<ErrorResponse> handlePickupTokenNotFound(PickupTokenNotFoundException e) {
        return buildErrorResponse(
                HttpStatus.NOT_FOUND,
                e.getMessage()
        );
    }

    @ExceptionHandler(PickupTokenAlreadyUsedException.class)
    public ResponseEntity<ErrorResponse> handlePickupTokenAlreadyUsed(PickupTokenAlreadyUsedException e) {
        return buildErrorResponse(
                HttpStatus.CONFLICT,
                e.getMessage()
        );
    }

    @ExceptionHandler(PickupTokenExpiredException.class)
    public ResponseEntity<ErrorResponse> handlePickupTokenExpired(PickupTokenExpiredException e) {
        return buildErrorResponse(
                HttpStatus.CONFLICT,
                e.getMessage()
        );
    }

    @ExceptionHandler(CannotAcquireLockException.class)
    public ResponseEntity<ErrorResponse> handleLockException(CannotAcquireLockException e) {
        return buildErrorResponse(
                HttpStatus.SERVICE_UNAVAILABLE,
                "다른 요청이 처리 중입니다. 잠시 후 다시 시도해 주세요."
        );
    }

    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorResponse> handleForbiddenException(ForbiddenException e) {
        return buildErrorResponse(
                HttpStatus.FORBIDDEN,
                e.getMessage()
        );
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorizedException(UnauthorizedException e) {
        return buildErrorResponse(
                HttpStatus.UNAUTHORIZED,
                e.getMessage()
        );
    }

    /* 공통화 작업 */
    private ResponseEntity<ErrorResponse> buildErrorResponse(
            HttpStatus status, String message) {

        return ResponseEntity.status(status)
                .body(new ErrorResponse(
                        status.value(),
                        status.name(),
                        message
                ));
    }
}

