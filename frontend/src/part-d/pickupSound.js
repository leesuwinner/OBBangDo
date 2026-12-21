// 개별 알림음 생성
function playTone(context, frequency, startTime, duration, type) {

    const oscillator = context.createOscillator();
    const gain = context.createGain();

    // 1. 음색 및 주파수 설정
    oscillator.type = type;
    oscillator.frequency.value = frequency;

    // 2. 음량 설정
    gain.gain.setValueAtTime(0.001, startTime);

    gain.gain.exponentialRampToValueAtTime(
        0.12,
        startTime + 0.02
    );

    gain.gain.exponentialRampToValueAtTime(
        0.001,
        startTime + duration
    );

    // 3. 오디오 연결
    oscillator.connect(gain);
    gain.connect(context.destination);

    // 4. 알림음 재생
    oscillator.start(startTime);
    oscillator.stop(startTime + duration);

    // 5. 재생 종료 후 연결 해제
    oscillator.onended = () => {
        oscillator.disconnect();
        gain.disconnect();
    };
}


// 수령 결과별 알림음
export function playPickupSound(context, outcome) {

    // 1. 오디오 실행 가능 여부 확인
    if (!context || context.state !== 'running') {
        return;
    }

    try {

        const now = context.currentTime;

        if (outcome === 'success') {

            // 성공음: 낮은 음에서 높은 음으로
            playTone(context, 660, now, 0.12, 'sine');

            playTone(
                context,
                880,
                now + 0.13,
                0.20,
                'sine'
            );

        } else {

            // 실패음: 낮은 음 두 번
            playTone(context, 330, now, 0.15, 'triangle');

            playTone(
                context,
                330,
                now + 0.20,
                0.15,
                'triangle'
            );
        }

    } catch (error) {

        console.warn('수령 알림음 재생 실패:', error);
    }
}