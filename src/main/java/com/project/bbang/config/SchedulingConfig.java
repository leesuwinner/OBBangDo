package com.project.bbang.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// @Scheduled가 붙은 메서드를 정해진 주기로 실행하게 켜는 설정
// 지금은 PaymentRecheckScheduler(오래 남은 승인 중 결제 정리)가 씀
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
