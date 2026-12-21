package com.project.bbang.client;

import com.project.bbang.dto.partC.payment.TossPaymentResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

// 토스페이먼츠 API를 부르는 클래스 (승인·취소)
// 시크릿 키는 서버에만 둠: application.properties → 환경변수 TOSS_SECRET_KEY
@Component
public class TossPaymentClient {
    private static final String BASE_URL = "https://api.tosspayments.com/v1/payments";

    private final RestClient restClient;
    private final String secretKey;

    public TossPaymentClient(@Value("${toss.secret-key:}") String secretKey) {
        this.secretKey = secretKey;
        // 토스 인증 방식: "시크릿키:"를 Base64로 바꿔서 Basic 인증 헤더에 넣음 (뒤에 콜론 꼭 붙이기)
        String encoded = Base64.getEncoder().encodeToString((secretKey + ":").getBytes(StandardCharsets.UTF_8));
        this.restClient = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Basic " + encoded)
                .build();
    }

    // 결제 승인: POST /v1/payments/confirm
    // 결제창 인증 후 10분 안에 불러야 함 (안 부르면 결제가 만료됨)
    public TossPaymentResponse confirm(String paymentKey, String orderId, int amount) {
        checkSecretKey();
        try {
            return restClient.post()
                    .uri("/confirm")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("paymentKey", paymentKey, "orderId", orderId, "amount", amount))
                    .retrieve()
                    .body(TossPaymentResponse.class);
        } catch (RestClientResponseException e) {
            throw toTossException(e);       // 토스가 에러로 응답함 (잔액 부족, 카드 거절 등)
        } catch (ResourceAccessException e) {
            throw new TossPaymentException(TossPaymentException.NETWORK_ERROR, "토스와 통신하지 못했습니다.");
        }
    }

    // 결제 조회: GET /v1/payments/{paymentKey}
    // 승인 API가 에러로 응답했거나 응답을 못 받았을 때, 실제로 승인됐는지 다시 확인하는 데 씀
    // (토스 가이드: 승인 API 실패를 곧바로 결제 실패로 보지 말고 조회 API로 먼저 확인하기)
    public TossPaymentResponse getPayment(String paymentKey) {
        checkSecretKey();
        try {
            return restClient.get()
                    .uri("/{paymentKey}", paymentKey)
                    .retrieve()
                    .body(TossPaymentResponse.class);
        } catch (RestClientResponseException e) {
            throw toTossException(e);
        } catch (ResourceAccessException e) {
            throw new TossPaymentException(TossPaymentException.NETWORK_ERROR, "토스와 통신하지 못했습니다.");
        }
    }

    // 결제 전액 취소: POST /v1/payments/{paymentKey}/cancel
    // idempotencyKey: 같은 키로 두 번 불러도 한 번만 취소됨(중복 환불 방지)
    public void cancel(String paymentKey, String cancelReason, String idempotencyKey) {
        checkSecretKey();
        try {
            restClient.post()
                    .uri("/{paymentKey}/cancel", paymentKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Idempotency-Key", idempotencyKey)
                    .body(Map.of("cancelReason", cancelReason))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            throw toTossException(e);
        } catch (ResourceAccessException e) {
            throw new TossPaymentException(TossPaymentException.NETWORK_ERROR, "토스와 통신하지 못했습니다.");
        }
    }

    // 토스 에러 응답 {"code": "...", "message": "..."} 에서 code와 message를 꺼냄
    private TossPaymentException toTossException(RestClientResponseException e) {
        try {
            Map<?, ?> body = e.getResponseBodyAs(Map.class);
            if (body != null && body.get("code") != null) {
                return new TossPaymentException(String.valueOf(body.get("code")), String.valueOf(body.get("message")));
            }
        } catch (RuntimeException ignored) {
            // 응답이 JSON이 아니면 아래 기본 메시지로
        }
        return new TossPaymentException("HTTP_" + e.getStatusCode().value(), "결제사 응답 오류");
    }

    // 시크릿 키가 들어 있는지 (승인·환불 기록을 남기기 전에 먼저 확인하려고)
    public boolean isConfigured() {
        return secretKey != null && !secretKey.isBlank();
    }

    private void checkSecretKey() {
        if (secretKey == null || secretKey.isBlank()) {
            throw new IllegalStateException("토스 시크릿 키가 설정되지 않았습니다. 환경변수 TOSS_SECRET_KEY를 확인하세요.");
        }
    }
}
