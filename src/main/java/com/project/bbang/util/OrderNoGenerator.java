package com.project.bbang.util;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

// 주문번호 만들기: 날짜 + 무작위 8자 (예: 20261209-K3F9Q2ZA)
// 토스 orderId 규칙(6~64자, 영문·숫자·-·_)에 맞춤
// 중복 확인은 DB를 봐야 해서 OrderService에서 함
public class OrderNoGenerator {
    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // 헷갈리는 0·O·1·I는 뺌
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private OrderNoGenerator() {} // static 메서드만 쓰는 클래스라 객체를 못 만들게 막음

    public static String generate() {
        StringBuilder sb = new StringBuilder(LocalDate.now().format(DATE)).append('-');
        for (int i = 0; i < 8; i++) {
            sb.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }
        return sb.toString();
    }
}
