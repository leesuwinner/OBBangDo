import { useState, useEffect, useRef } from 'react';
import { playPickupSound } from './pickupSound.js';


function isValidPickupToken(value) {

    const uuidPattern =
        /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

    return uuidPattern.test(value);
}

function getCameraErrorMessage(error) {

    switch (error?.name) {

        case 'NotAllowedError':
            return '카메라 접근 권한이 거부되었습니다. 브라우저 설정에서 카메라 권한을 확인해 주세요.';

        case 'NotFoundError':
            return '사용 가능한 카메라를 찾을 수 없습니다.';

        case 'NotReadableError':
            return '카메라를 사용할 수 없습니다. 다른 프로그램에서 사용 중인지 확인해 주세요.';

        case 'OverconstrainedError':
            return '현재 장치에서 요청한 카메라 설정을 지원하지 않습니다.';

        case 'AbortError':
            return '카메라 실행이 중단되었습니다. 다시 시도해 주세요.';

        case 'SecurityError':
            return '보안 설정으로 인해 카메라를 사용할 수 없습니다.';

        default:
            return error?.message || '카메라 실행에 실패했습니다.';
    }
}

export default function QrScanner({
    onDetected,
    cameraOpen,
    setCameraOpen,
    cameraError,
    setCameraError,
    onReportPickupUnknown,
    disabled = false
}) {
    // 카메라 준비 상태
    const [cameraReady, setCameraReady] = useState(false);

    // 실제 video DOM 요소 참조
    const videoRef = useRef(null);

    // 오디오 실행 환경 관리
    const audioContextRef = useRef(null);

    // 알림음 사용 여부
    const soundEnabledRef = useRef(true);

    // 오디오 실행 환경 초기화
    function initializeAudio() {

        try {

            const AudioContextClass =
                window.AudioContext ||
                window.webkitAudioContext;

            if (!AudioContextClass) {
                return;
            }

            // 기존 AudioContext가 없거나 종료된 경우 생성
            if (
                !audioContextRef.current ||
                audioContextRef.current.state === 'closed'
            ) {
                audioContextRef.current =
                    new AudioContextClass();
            }

            // 브라우저에서 오디오가 정지된 경우 활성화
            if (audioContextRef.current.state === 'suspended') {

                audioContextRef.current.resume().catch(error => {
                    console.warn('오디오 활성화 실패:', error);
                });
            }

        } catch (error) {

            console.warn('오디오 초기화 실패:', error);
        }
    }


    // 카메라 시작
    function handleStartCamera() {
        if(disabled || cameraOpen){
            return;
        }

        initializeAudio();

        setCameraError(previousError =>
            previousError?.kind === 'temporary'
                ? null
                : previousError
        );
        setCameraReady(false);

        // 이전에 인식한 토큰 제거
        onDetected?.('');

        setCameraOpen(true);
    }

    // 카메라 종료
    function handleStopCamera() {
        setCameraOpen(false);
        setCameraReady(false);
    }

    useEffect(() => {
        // 1. 카메라가 닫혀 있으면 실행하지 않음
        if (!cameraOpen) {
            return;
        }

        // 2. 현재 Effect의 카메라 자원 관리
        let stream = null;
        let cancelled = false;

        // 2.1 QR 스캔 제어 객체
        let scannerControls = null;

        // 2.2 현재 QR 수령 처리 진행 여부
        let processing = false;

        // 2.3 현재 카메라 세션에서 처리 시도한 토큰 목록
        const processedTokens = new Set();

        // 3. 현재 video DOM 요소 확보
        const video = videoRef.current;

        // 4. 카메라 자원 해제 함수
        function releaseCamera(){

            // 1. ZXing 스캔 종료
            if(scannerControls){
                scannerControls.stop();
                scannerControls = null;
            }

            // 2. 카메라 영상 자원 해제
            if(stream){
                stream.getTracks().forEach(track => track.stop());

                if(video && video.srcObject === stream){
                    video.srcObject=null;
                }
                stream=null;
            }
        }

        function stopScanSession(message, kind = 'temporary') {

            cancelled = true;

            releaseCamera();

            setCameraReady(false);
            setCameraOpen(false);

            if (message) {

                setCameraError(previousError =>
                    previousError && previousError.kind !== 'temporary'
                        ? previousError
                        : { kind, message }
                );
            }
        }

        function playScanSound(outcome) {
            if (!soundEnabledRef.current) {
                return;
            }

            playPickupSound(
                audioContextRef.current,
                outcome
            );
        }

        // 5. 비동기 카메라 실행
        async function startCamera() {
            
            try{
                // 6. 카메라 사용 가능 환경 검증
                if(!navigator.mediaDevices?.getUserMedia){
                    throw new Error('카메라를 사용할 수 없는 환경입니다.');
                }

                // 6.1 Zxing 라이브러리 동적 로딩
                const {BrowserQRCodeReader} = await import('@zxing/browser');

                // 6.2 라이브러리 로딩 중 카메라 종료 여부 확인
                if(cancelled){
                    return;
                }

                // 7. 카메라 사용 권한 및 영상 요청
                stream = await navigator.mediaDevices.getUserMedia({
                    video: {
                        facingMode: {
                            ideal: 'environment'
                        }
                    },
                    audio: false
                });

                // 8. 권한 승인 전에 카메라를 종료한 경우
                if(cancelled){
                    releaseCamera();
                    return;
                }

                // 9. video 요소 존재 여부 검증
                if(!video){
                    throw new Error('카메라 영상 요소를 찾을 수 없습니다.');
                }

                // 10. 카메라 영상 연결
                video.srcObject = stream;

                // 11. 카메라 종료 여부 재확인
                if(cancelled){
                    releaseCamera();
                    return;
                }

                // 12. QR Scanner 객체 생성
                const reader = new BrowserQRCodeReader();

                // 13. 기존 카메라 영상에서 QR 코드 연속 탐색
const controls = await reader.decodeFromVideoElement(
    video,
    async (result, error, activeControls) => {

        // 14. 종료 상태 및 수령 처리 중 추가 인식 차단
        if (cancelled || processing || !result) {
            return;
        }

        scannerControls = activeControls;

        // 15. QR 인증 토큰 추출
        const value = result.getText().trim();

        // 16. QR 인증 토큰 형식 검증
        if (!isValidPickupToken(value)) {

            processing = true;

            playScanSound('failure');

            try {
                await onDetected?.('');

                if (!cancelled) {
                    stopScanSession(
                        '올바른 QR 인증 토큰이 아닙니다. ' +
                        '오빵도에서 발급한 QR 코드를 스캔해 주세요.'
                    );
                }
            } catch {
                if (!cancelled) {
                    stopScanSession('QR 처리 중 오류가 발생했습니다.');
                }
            }

            return;
        }

        // 17. 동일 토큰 반복 인식 차단
        if (processedTokens.has(value)) {
            return;
        }

        // 18. 추가 인식 잠금
        processing = true;

        // 19. 처리 시도한 토큰 저장
        processedTokens.add(value);

        setCameraError(previousError =>
            previousError?.kind === 'temporary'
                ? null
                : previousError
        );

        try {

            const response = await onDetected?.(value);
            const outcome = response?.outcome;

            // 카메라 종료 여부와 관계없이 예상 밖 수령 결과 중앙 보고
            const isKnownOutcome = [
                'success',
                'rejected',
                'uncertain',
                'auth-error',
                'busy',
                'blocked',
                'manual-ready'
            ].includes(outcome);

            if (!isKnownOutcome) {
                onReportPickupUnknown?.();
            }

            if (cancelled) {
                return;
            }

            // 중요 오류 복구 대기 중 수령 요청이 차단된 경우
            if (response?.outcome === 'blocked') {

                stopScanSession();

                return;
            }

            // 수동 수령 모드
            if (response?.outcome === 'manual-ready') {

                stopScanSession();

                return;
            }

            // 실제 수령 처리 결과에 따른 알림음
            playScanSound(
                response?.outcome === 'success'
                    ? 'success'
                    : 'failure'
            );

            // 22. 처리 결과에 따른 연속 스캔 판단
            switch (response?.outcome) {

                case 'success':

                    // 수령 성공 후 배송 회차 재조회 실패
                    if (response.roundSyncFailed) {
                        stopScanSession(
                            '상품 수령은 완료되었습니다. ' +
                            '배송 회차를 다시 조회한 후 스캔을 시작해 주세요.',
                            'round-sync'
                        );
                    }

                    break;

                case 'rejected':

                    // 수령 거부 메시지는 Container에서 표시
                    // 다음 고객의 QR 인식 허용
                    break;

                case 'uncertain':

                    stopScanSession(
                        '수령 처리 결과가 불확실합니다. ' +
                        '주문 상태를 확인한 후 다시 시작해 주세요.',
                        'uncertain'
                    );

                    break;

                case 'auth-error':

                    stopScanSession(
                        '관리자 인증 또는 권한을 확인해 주세요.',
                        'auth'
                    );

                    break;

                case 'busy':

                    stopScanSession(
                        '다른 요청이 진행 중입니다. 다시 시작해 주세요.'
                    );

                    break;

                default:

                    stopScanSession(
                        '수령 처리 결과를 확인할 수 없습니다.',
                        'unknown'
                    );
            }
        } catch {

            // 카메라 종료 이후에도 수령 처리 예외는 중앙 보고
            onReportPickupUnknown?.();

            if (!cancelled) {

                playScanSound('failure');

                stopScanSession(
                    '수령 처리 중 오류가 발생했습니다. ' +
                    '주문 상태를 확인해 주세요.',
                    'unknown'
                );
            }

        } finally {

            // 23. 다음 QR 인식 허용
            processing = false;
        }
    }
);

// 24. Scanner 준비 중 카메라가 종료된 경우
if (cancelled) {
    controls.stop();
    return;
}

scannerControls = controls;

// Scanner 준비 완료
setCameraReady(true);

            } catch (error) {

                // 오류 발생 시 카메라 자원 해제
                releaseCamera();

                if (!cancelled) {

                    setCameraError(previousError =>
                        previousError && previousError.kind !== 'temporary'
                            ? previousError
                            : {
                                kind: 'temporary',
                                message: getCameraErrorMessage(error)
                            }
                    );

                    setCameraReady(false);
                    setCameraOpen(false);
                }
            }
        }

        // 20. 카메라 실행
        startCamera();

        // 21. Cleanup
        return () => {
            cancelled = true;
            releaseCamera();
        };

    }, [cameraOpen,
        onDetected, 
        onReportPickupUnknown,
        setCameraOpen,
        setCameraError
    ]);

    // 컴포넌트 종료 시 오디오 자원 해제
    useEffect(() => {

        return () => {

            const context = audioContextRef.current;

            audioContextRef.current = null;

            if (context && context.state !== 'closed') {

                context.close().catch(error => {
                    console.warn(
                        '오디오 자원 해제 실패:',
                        error
                    );
                });
            }
        };

    }, []);

    return (
        <div className="obd-qr-scanner">
            <button
                type="button"
                className="obd-button"
                onClick={handleStartCamera}
                disabled={disabled || cameraOpen}
            >
                카메라 시작
            </button>
            <button
                type="button"
                className="obd-button"
                onClick={handleStopCamera}
                disabled={!cameraOpen}
            >
                카메라 종료
            </button>
            <label>
                <input 
                    type="checkbox" 
                    defaultChecked
                    onChange={ e => {
                        soundEnabledRef.current = 
                        e.target.checked
                    }}/>
                    수령 알림음 사용
            </label>

            {cameraOpen && (
                <video
                    ref={videoRef}
                    playsInline
                    muted
                />
            )}

            {cameraOpen && !cameraReady && (
                <p role="status">카메라를 준비하고 있습니다...</p>
            )}

            {cameraError && (
                <p className="obd-admin-order-error" role="alert">
                    {cameraError.message}
                </p>
            )}

        </div>
    );
}