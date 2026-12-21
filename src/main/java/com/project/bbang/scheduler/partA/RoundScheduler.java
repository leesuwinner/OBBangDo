package com.project.bbang.scheduler.partA;

import com.project.bbang.service.partA.RoundService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// 10초마다 마감 시각이 지난 회차를 확정/불발로 판정해요. (@EnableScheduling은 config/SchedulingConfig에 이미 있어요)
@Component
public class RoundScheduler {

    private final RoundService roundService;

    public RoundScheduler(RoundService roundService) {
        this.roundService = roundService;
    }

    @Scheduled(fixedRate = 10000)
    public void checkRounds() {
        roundService.closeDueRounds();
    }
}
