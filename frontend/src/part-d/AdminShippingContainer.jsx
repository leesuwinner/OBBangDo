import { useState, useRef, useCallback } from 'react';
import { getAdminOrder, updateOrderStatus, getAdminShippingRounds, updateDeliveryRoundStatus } from '../api/orderApi.js';
import AdminShippingPage from './AdminShippingPage.jsx';
import { verifyPickupToken, recoverPickupResult } from '../api/pickupApi.js';

const NEXT_ORDER_STATUS = {
    RECEIVED: 'CONFIRMED',
    CONFIRMED: 'READY',
    READY: 'DEPARTED',
    DEPARTED: 'WAITING_PICKUP'
};

export default function AdminShippingContainer(pageProps) {

    // 1. 상태 관리
    const [orderDetail, setOrderDetail] = useState(null);
    const [orderLoading, setOrderLoading] = useState(false);
    const [orderError, setOrderError] = useState('');
    const [orderUpdating, setOrderUpdating] = useState(false);
    const [orderNotice, setOrderNotice] = useState('');
    const [shippingRounds, setShippingRounds] = useState([]);
    const [roundLoading, setRoundLoading] = useState(false);
    const [roundError, setRoundError] = useState('');
    const [roundUpdating, setRoundUpdating] = useState(null);
    const [roundNotice, setRoundNotice] = useState('');

    // 1.1QR 수령 처리 결과
    const [pickupResult, setPickupResult] = useState(null);
    // 1.2 QR 검증 요청 진행 여부
    const [pickupPending, setPickupPending] = useState(false);
    // 1.3 QR 검증 오류 메시지
    const [pickupError, setPickupError] = useState('');
    // 1.4 현재 작업의 수령 성공 건수
    const [pickupSuccessCount, setPickupSuccessCount] = useState(0);
    // 1.5 수령 작업 제한 상태
    const [pickupRecovery, setPickupRecovery] = useState(null);
    // 1.6 수령 결과 복구 조회 데이터
    const [pickupRecoveryResult, setPickupRecoveryResult] = useState(null);
    // 1.7 수령 결과 복구 조회 오류
    const [pickupRecoveryError, setPickupRecoveryError] = useState('');
    

    // 2. 중복 요청 방지
    const orderRequestRef = useRef(false);
    // 2.1 배송 회차 중복 요청 방지
    const roundRequestRef = useRef(false);
    // 2.2 QR 수령 처리 중복 요청 방지
    const pickupRequestRef = useRef(false);
    // 2.3 중요 오류 발생 시 수령 요청 차단
    const pickupRecoveryRef = useRef(null);
    // 2.4 복구 대상 QR 인증 토큰 보관
    const pickupRecoveryTokenRef = useRef(null);

    // 수령 작업 제한 설정
    const blockPickup = useCallback((
        kind,
        message,
        recoveryToken = null
    ) => {

        const canRecover = 
            ['uncertain', 'auth', 'unknown'].includes(kind) && 
            typeof recoveryToken === 'string' &&
            recoveryToken.trim().length > 0;

        const recovery = {
            kind,
            message,
            canRecover
        };

        // 복구 대상 QR 토큰 보관
        pickupRecoveryTokenRef.current = canRecover ? recoveryToken : null;

        // 즉시 API 요청 차단
        pickupRecoveryRef.current = recovery;

        // 이전 복구 조회 결과 초기화
        setPickupRecoveryResult(null);
        setPickupRecoveryError('');

        // 화면 상태 반영
        setPickupRecovery(recovery);

    }, []);


    // 수령 작업 제한 해제
    const clearPickupRecovery = useCallback(() => {

        // 복구 대상 QR 토큰 제거
        pickupRecoveryTokenRef.current=null;

        // 수령 작업 제한 해제
        pickupRecoveryRef.current = null;

        // 복구 관련 상태 초기화
        setPickupRecoveryResult(null);
        setPickupRecoveryError('');

        setPickupRecovery(null);

    }, []);

    // 3. 관리자 주문 조회
    async function handleLookupOrder(orderNumber) {

        if (orderRequestRef.current || roundRequestRef.current || pickupRequestRef.current) {
            return;
        }

        setOrderNotice('');

        const value = orderNumber.trim();

        // 4. 빈 주문번호 검증
        if (!value) {
            setOrderDetail(null);
            setOrderError('주문번호를 입력해 주세요.');
            return;
        }

        // 5. 요청 시작
        orderRequestRef.current = true;
        setOrderLoading(true);
        setOrderError('');
        setOrderDetail(null);

        try {

            // 6. 관리자 주문 조회 API 호출
            const result = await getAdminOrder(value);

            // 7. 조회 결과 저장
            setOrderDetail(result);

        } catch (error) {

            // 8. 오류 메시지 저장
            setOrderError(
                error.response?.data?.message
                || '주문 조회에 실패했습니다.'
            );

        } finally {

            // 9. 요청 종료
            orderRequestRef.current = false;
            setOrderLoading(false);
        }
    }


async function handleUpdateStatus(nextStatus) {

    // 1. 중복 요청 차단 및 조회 주문 확인
    if (orderRequestRef.current || roundRequestRef.current || pickupRequestRef.current || !orderDetail) {
        return;
    }

    setOrderError('');
    setOrderNotice('');

    // 2. 허용된 상태 전이 검증
    const allowedNextStatus = NEXT_ORDER_STATUS[orderDetail.status];

    if (!allowedNextStatus ||
        allowedNextStatus !== nextStatus) {

        setOrderError('변경할 수 없는 주문 상태입니다.');
        return;
    }

    // 3. 요청 시작
    orderRequestRef.current = true;
    setOrderUpdating(true);

    try {

        // 4. 주문 상태 변경 API 호출
        const result = await updateOrderStatus(
            orderDetail.orderNumber,
            nextStatus
        );

        // 5. 변경된 주문 정보 반영
        setOrderDetail(result);

        // 6. 성공 메시지 설정
        setOrderNotice('주문 상태가 변경되었습니다.');

        // 6.1 기존 배송 회차 메시지 초기화
        setRoundError('');
        setRoundNotice('');

        // 6.2 배송 회차 목록 동기화
        try {

            const updatedRounds = await getAdminShippingRounds();

            setShippingRounds(updatedRounds);

        } catch {

            // 6.3 배송 회차 목록 재조회 실패
            setShippingRounds([]);

            setRoundError(
                '주문 상태 변경은 성공했지만, ' +
                '최신 배송 회차 목록을 불러오지 못했습니다. ' +
                '배송 회차를 다시 조회해 주세요.'
            );
        }

    } catch (error) {

        // 7. HTTP 응답 코드 확인
        const httpStatus = error.response?.status;

        // 8. 서버 처리 결과가 불확실한 상황
        const isUncertainResult =
            !error.response ||
            httpStatus >= 500 ||
            httpStatus === 408 ||
            httpStatus === 429;

        if (isUncertainResult) {

            setOrderError(
                '주문 상태 변경 결과를 확인할 수 없습니다. ' +
                '주문을 다시 조회해 주세요.'
            );

            setOrderDetail(null);

            // 배송 회차 데이터 초기화
            setShippingRounds([]);
            setRoundNotice('');
            setRoundError(
                '주문 상태 변경 결과가 불확실합니다. '+
                '배송 회차를 다시 조회해 주세요.'
            );

        } else {

            // 9. 일반적인 서버 오류 메시지 처리
            setOrderError(
                error.response?.data?.message ||
                '주문 상태 변경에 실패했습니다.'
            );

            // 10. 기존 주문 상세 정보 제거
            if ([401, 403, 404, 409].includes(httpStatus)) {
                setOrderDetail(null);

                // 배송 회차 데이터 초기화
                setShippingRounds([]);
                setRoundNotice('');
                setRoundError('배송 회차를 다시 조회해 주세요.');
            }
        }

    } finally {

        // 11. 요청 종료
        orderRequestRef.current = false;
        setOrderUpdating(false);
    }
}

async function handleLookupRounds() {

    // 1. 중복 요청 차단
    if (
        roundRequestRef.current ||
        orderRequestRef.current ||
        pickupRequestRef.current
    ) {
        return false;
    }

    // 2. 요청 시작 및 상태 초기화
    roundRequestRef.current = true;

    setRoundLoading(true);
    setRoundError('');
    setRoundNotice('');
    setShippingRounds([]);

    try {

        // 3. API 호출
        const result = await getAdminShippingRounds();

        // 3.1 배송 회차 응답 형식 검증
        if (!Array.isArray(result)) {

            throw new Error(
                '올바르지 않은 배송 회차 응답입니다.'
            );
        }

        // 4. 조회 결과 저장
        setShippingRounds(result);

        // 배송 회차 동기화 오류만 수령 제한 해제
        if(pickupRecoveryRef.current?.kind === 'round-sync'){
            clearPickupRecovery();
        }

        // 5. 조회 성공 반환
        return true;

    } catch (error) {

        // 6. 오류 메시지 처리
        setRoundError(
            error.response?.data?.message ||
            '배송 회차 조회에 실패했습니다.'
        );

        // 7. 조회 실패 반환
        return false;

    } finally {

        // 8. 요청 종료
        roundRequestRef.current = false;
        setRoundLoading(false);
    }
}

async function handleUpdateRoundStatus(deliveryRoundId, nextStatus) {
    // 1. 중복 요청 차단
    if (roundRequestRef.current || orderRequestRef.current || pickupRequestRef.current) {  
        return;
    }

    // 2. 기존 오류 및 성공 메시지 초기화
    setRoundError('');
    setRoundNotice(''); 

    // 3. 변경할 배송 회차 찾기
    const round = shippingRounds.find(item => item.id === deliveryRoundId);

    // 4. 배송 회차 존재 여부 검증
    if (!round) {
        setRoundError('해당 배송 회차를 찾을 수 없습니다.');
        return;
    }

    // 4.1 상태 변경 가능 여부 검증
    if (!round.nextStatus || round.nextStatus !== nextStatus) {
        setRoundError('변경할 수 없는 배송 회차 상태입니다.');
        return;
    }

    // 5. 요청 시작
    roundRequestRef.current = true;
    setRoundUpdating(deliveryRoundId);

    // 상태 변경 성공 여부를 추적하는 변수
    let updateSucceeded = false; 

    // 이후 try-catch-finally 구현 예정
    try {
    // 6. 회차별 일괄 상태 변경 API 호출
    const result = await updateDeliveryRoundStatus(deliveryRoundId, nextStatus);
    updateSucceeded = true; // 상태 변경 성공으로 설정

    // 7. 성공 메시지 설정
    setRoundNotice(`${result.updatedCount}건의 주문 상태가 변경되었습니다.`);

    // 8. 기존 개별 주문 정보 초기화
    setOrderDetail(null);
    setOrderError('');
    setOrderNotice('');

    const updatedRounds = await getAdminShippingRounds();

    // 배송 회차 응답 형식 검증
    if (!Array.isArray(updatedRounds)) {

        throw new Error(
            '올바르지 않은 배송 회차 응답입니다.'
        );
    }

    setShippingRounds(updatedRounds);

    } catch (error) {
        if(updateSucceeded) {
            setRoundError('배송 회차 상태 변경은 성공했지만, 최신 목록을 불러오지 못했습니다. 배송 회차를 다시 조회해 주세요.');
            setShippingRounds([]);
        } else {

        const httpStatus = error.response?.status;

        const isUncertainResult =
            !error.response ||
            httpStatus >= 500 ||
            httpStatus === 408 ||
            httpStatus === 429;

        if (isUncertainResult) {
            // 2. 상태 변경 결과 불확실
            setRoundError('배송 회차 상태 변경 결과가 불확실합니다. 배송 회차를 다시 조회해 주세요.');
            setShippingRounds([]);
            // 개별 주문 상세 정보 및 관련 메시지 초기화
            setOrderDetail(null);
            setOrderError('');
            setOrderNotice('');
        } else {
            // 3. 일반적인 서버 오류 메시지 처리
            setRoundError(
                error.response?.data?.message ||
                '배송 회차 상태 변경에 실패했습니다.'
            );
            // 401, 403, 404, 409인 경우
            if ([401, 403, 404, 409].includes(httpStatus)) {
                // 배송 회차 목록 및 개별 주문 상세 정보 초기화
                setShippingRounds([]);
                setOrderDetail(null);
                setOrderError('');
                setOrderNotice('');
            }
        }
    }
    } finally {
    roundRequestRef.current = false;
    setRoundUpdating(null);
    }
}

const handleVerifyToken = useCallback(async (token) => {

    // 0. 중요 오류 발생 시 수령 요청 차단
    if(pickupRecoveryRef.current !== null){
        return{
            outcome: 'blocked',
            recoveryKind: pickupRecoveryRef.current.kind
        };
    }

    // 1. 상호 중복 요청 차단
    if (
        pickupRequestRef.current ||
        orderRequestRef.current ||
        roundRequestRef.current
    ) {
        return {outcome : 'busy'};
    }

    // 2. 기존 결과 및 오류 초기화
    setPickupResult(null);
    setPickupError('');

    // 3. QR 토큰 검증
    const value = token.trim();

    if (!value) {
        setPickupError('QR 인증 토큰을 입력해 주세요.');
        return {outcome:'invalid'};
    }

    // 4. 요청 시작
    pickupRequestRef.current = true;
    setPickupPending(true);

    try {

        // 5. 관리자 QR 수령 처리 API 호출
        const result = await verifyPickupToken(value);

        // 5.1 수령 성공 응답의 필수 정보 검증
        const isValidPickupResult =
            result?.status === 'PICKED_UP' &&
            typeof result.orderNumber === 'string' &&
            result.orderNumber.trim().length > 0 &&
            typeof result.pickedUpAt === 'string' &&
            result.pickedUpAt.trim().length > 0;

        // 5.2 예상하지 못한 응답 처리
        if (!isValidPickupResult) {

            const message =
                '서버의 수령 처리 응답을 확인할 수 없습니다. ' +
                '해당 주문의 수령 기록을 확인해 주세요.';

            setPickupError(message);

            setOrderDetail(null);
            setOrderError('');
            setOrderNotice('');

            setShippingRounds([]);
            setRoundNotice('');
            setRoundError('배송 회차를 다시 조회해 주세요.');

            blockPickup(
                'unknown',
                message,
                value
            );

            return { outcome: 'unknown' };
        }

        // 6. 수령 성공 결과 저장
        setPickupResult(result);

        // 6.1 수령 성공 건수 증가
        setPickupSuccessCount(previousCount => previousCount+1);

        // 7. 기존 개별 주문 상세 정보 초기화
        setOrderDetail(null);
        setOrderError('');
        setOrderNotice('');

        // 8. 기존 배송 회차 메시지 초기화
        setRoundError('');
        setRoundNotice('');

        // 9. 배송 회차 목록 자동 동기화
        try {

            const updatedRounds = await getAdminShippingRounds();

            setShippingRounds(updatedRounds);

            return {
                outcome: 'success',
                roundSyncFailed: false
            };

        } catch {

            // 10. 수령 성공 후 배송 회차 재조회 실패
            setShippingRounds([]);

            setRoundError(
                '상품 수령은 완료되었지만, ' +
                '최신 배송 회차 목록을 불러오지 못했습니다. ' +
                '배송 회차를 다시 조회해 주세요.'
            );

            // 배송 회차 동기화 완료 전까지 추가 수령 제한
            blockPickup(
                'round-sync',
                '상품 수령은 완료되었습니다. '+
                '배송 회차를 다시 조회한 후 수령 작업을 진행해 주세요.'
            );

            return{
                outcome: 'success',
                roundSyncFailed: true
            };
        }

    } catch (error) {

        // 11. HTTP 상태 코드 확인
        const httpStatus = error?.response?.status;

        // 12. 수령 처리 결과가 불확실한 상황
        const isUncertainResult =
            !error?.response ||
            httpStatus >= 500 ||
            httpStatus === 408 ||
            httpStatus === 429;

        if (isUncertainResult) {

            setPickupError(
                '상품 수령 처리 결과를 확인할 수 없습니다. ' +
                '주문 상태를 다시 조회해 주세요.'
            );

        } else {

            // 13. 일반적인 서버 오류 처리
            setPickupError(
                error?.response?.data?.message ||
                'QR 수령 처리에 실패했습니다.'
            );
        }

        // 14. 오래된 주문 및 배송 회차 정보 제거
        if (
            isUncertainResult ||
            [401, 403, 404, 409].includes(httpStatus)
        ) {
            setOrderDetail(null);
            setOrderError('');
            setOrderNotice('');

            setShippingRounds([]);
            setRoundNotice('');
            setRoundError('배송 회차를 다시 조회해 주세요.');
        }

        // 15. 인증 및 권한 오류
        if ([401, 403].includes(httpStatus)) {

            const message = httpStatus === 401
                ? '관리자 로그인 상태를 확인해 주세요. ' +
                '인증 확인 후 다시 복구 조회해 주세요.'
                : '관리자 권한이 확인되지 않습니다. ' +
                '권한 확인 후 다시 복구 조회해 주세요.';

            setPickupRecoveryError(message);

            return { outcome: 'auth-error' };
        }

        // 16. 인증 및 관리자 권한 오류
        if ([401, 403].includes(httpStatus)) {

            const message = httpStatus === 401
                ? '관리자 로그인 상태를 확인해 주세요. ' +
                '인증 확인 후 수령 결과 복구 조회를 진행해 주세요.'
                : '관리자 권한이 필요합니다. ' +
                '권한 확인 후 수령 결과 복구 조회를 진행해 주세요.';

            setPickupError(message);

            blockPickup(
                'auth',
                message,
                value
            );

            return { outcome: 'auth-error' };
        }

        // 17. 기존 API 계약에 따른 일반적인 수령 거부
        if ([400, 404, 409].includes(httpStatus)) {

            return { outcome: 'rejected' };
        }

        // 17.1 예상하지 못한 HTTP 오류
        const message =
            '예상하지 못한 수령 처리 오류가 발생했습니다. ' +
            '해당 주문의 수령 기록을 확인해 주세요.';

        setPickupError(message);

        setOrderDetail(null);
        setOrderError('');
        setOrderNotice('');

        setShippingRounds([]);
        setRoundNotice('');
        setRoundError('배송 회차를 다시 조회해 주세요.');

        blockPickup(
            'unknown',
            message,
            value
        );

        return { outcome: 'unknown' };

    } finally {
        // 18. 요청 잠금 해제
        pickupRequestRef.current = false;
        setPickupPending(false);
    }
}, [blockPickup]);

    // 관리자 수령 결과 복구 조회
const handleRecoverPickupResult = useCallback(async () => {

    // 1. 현재 복구 대상 정보 확인
    const recovery = pickupRecoveryRef.current;
    const recoveryToken = pickupRecoveryTokenRef.current;

    // 2. 복구 가능 여부 검증
    if (!recovery || !recovery.canRecover || !recoveryToken) {

        return { outcome: 'unavailable' };
    }

    // 3. 중복 요청 및 다른 작업 진행 여부 확인
    if (
        pickupRequestRef.current ||
        orderRequestRef.current ||
        roundRequestRef.current
    ) {

        return { outcome: 'busy' };
    }

    // 4. 복구 요청 시작
    pickupRequestRef.current = true;
    setPickupPending(true);

    setPickupRecoveryResult(null);
    setPickupRecoveryError('');

    try {

        // 5. 수령 결과 복구 API 호출
        const result = await recoverPickupResult(recoveryToken);

        // 6. 기존 복구 대상 변경 여부 확인
        if (pickupRecoveryRef.current !== recovery) {

            return { outcome: 'stale' };
        }

        // 7. 복구 응답 필수 정보 검증
        const isValidRecoveryResult =
            typeof result?.orderNumber === 'string' &&
            result.orderNumber.trim().length > 0 &&
            typeof result.orderStatus === 'string' &&
            result.orderStatus.trim().length > 0 &&
            typeof result.tokenUsed === 'boolean' &&
            Number.isSafeInteger(result.pickupHistoryCount) &&
            result.pickupHistoryCount >= 0 &&
            ['CONFIRMED_PICKED_UP', 'UNRESOLVED']
                .includes(result.recoveryStatus) &&
            (
                (
                    result.tokenUsed === true &&
                    typeof result.tokenUsedAt === 'string' &&
                    result.tokenUsedAt.trim().length > 0
                ) ||
                (
                    result.tokenUsed === false &&
                    result.tokenUsedAt === null
                )
            );

        // 8. 비정상 복구 응답 처리
        if (!isValidRecoveryResult) {

            setPickupRecoveryError(
                '복구 조회 응답이 올바르지 않습니다. ' +
                '수령 작업 제한을 유지합니다.'
            );

            return { outcome: 'invalid-response' };
        }

        // 9. 수령 완료 판단 조건 확인
        const isConfirmedPickup =
            result.orderStatus === 'PICKED_UP' &&
            result.tokenUsed === true &&
            result.pickupHistoryCount === 1;

        // 10. 서버 복구 결과와 실제 응답 정보 비교
        if (
            (result.recoveryStatus === 'CONFIRMED_PICKED_UP') !==
            isConfirmedPickup
        ) {

            setPickupRecoveryError(
                '수령 기록의 복구 결과가 일치하지 않습니다. ' +
                '관리자 확인이 필요합니다.'
            );

            return { outcome: 'invalid-response' };
        }

        // 11. 검증된 복구 결과만 화면 상태에 저장
        setPickupRecoveryResult({
            orderNumber: result.orderNumber,
            orderStatus: result.orderStatus,
            tokenUsed: result.tokenUsed,
            tokenUsedAt: result.tokenUsedAt,
            pickupHistoryCount: result.pickupHistoryCount,
            recoveryStatus: result.recoveryStatus
        });

        // 12. 수령 완료 기록 확인
        if (isConfirmedPickup) {

            setRoundError('');
            setRoundNotice('');

            try {

                // 12.1 최신 배송 회차 목록 조회
                const updatedRounds =
                    await getAdminShippingRounds();

                // 12.2 복구 대상 변경 여부 재확인
                if (pickupRecoveryRef.current !== recovery) {

                    return { outcome: 'stale' };
                }

                // 12.3 배송 회차 응답 형식 검증
                if (!Array.isArray(updatedRounds)) {

                    throw new Error(
                        '올바르지 않은 배송 회차 응답입니다.'
                    );
                }

                // 12.4 최신 배송 회차 목록 반영
                setShippingRounds(updatedRounds);

                // 12.5 오래된 수령 오류 메시지 제거
                setPickupError('');

                // 12.6 기존 개별 주문 정보 초기화
                setOrderDetail(null);
                setOrderError('');
                setOrderNotice('');

                // 12.7 수령 작업 제한 해제
                clearPickupRecovery();

                // 12.8 복구 완료 안내
                setRoundNotice(
                    `${result.orderNumber} 주문의 수령 완료 기록을 ` +
                    '확인하고 배송 회차를 동기화했습니다. ' +
                    '수령 작업을 다시 진행할 수 있습니다.'
                );

                return { outcome: 'recovered' };

            } catch (error) {

            // 12.9 복구 대상 변경 여부 확인
            if (pickupRecoveryRef.current !== recovery) {

                return { outcome: 'stale' };
            }

            // 12.10 최신 배송 회차 목록 초기화
            setShippingRounds([]);

            const httpStatus = error?.response?.status;

            // 12.11 회차 동기화 중 인증 및 권한 오류
            if ([401, 403].includes(httpStatus)) {

                const message = httpStatus === 401
                    ? '수령 완료 기록은 확인했지만, ' +
                    '관리자 로그인 상태를 확인해야 합니다.'
                    : '수령 완료 기록은 확인했지만, ' +
                    '배송 회차 조회 권한이 확인되지 않습니다.';

                setRoundError(message);

                setPickupRecoveryError(
                    message +
                    ' 인증 또는 권한 확인 후 다시 복구 조회해 주세요.'
                );

                return { outcome: 'auth-error' };
            }

            // 12.12 일반적인 배송 회차 동기화 실패
            setRoundError(
                '수령 완료 기록은 확인했지만, ' +
                '배송 회차 목록을 불러오지 못했습니다.'
            );

            setPickupRecoveryError(
                '배송 회차 동기화에 실패했습니다. ' +
                '수령 결과 복구 조회를 다시 실행해 주세요.'
            );

            // 기존 복구 대상 및 수령 제한 유지
            return { outcome: 'round-sync-failed' };
        }
        }

        // 13. 수령 결과 미확정
        return { outcome: 'unresolved' };

    } catch (error) {

        // 14. 기존 복구 대상이 변경되었다면 결과 무시
        if (pickupRecoveryRef.current !== recovery) {

            return { outcome: 'stale' };
        }

        const httpStatus = error?.response?.status;

        // 15. 인증 및 권한 오류
        if ([401, 403].includes(httpStatus)) {

            setPickupRecoveryError(
                '관리자 인증 또는 권한을 확인한 후 ' +
                '다시 복구 조회해 주세요.'
            );

            return { outcome: 'auth-error' };
        }

        // 16. 복구 대상 토큰을 찾을 수 없는 경우
        if (httpStatus === 404) {

            setPickupRecoveryError(
                '복구 대상 수령 기록을 찾을 수 없습니다. ' +
                '관리자 확인이 필요합니다.'
            );

            return { outcome: 'not-found' };
        }

        // 17. 기타 복구 조회 실패
        setPickupRecoveryError(
            '수령 결과 복구 조회에 실패했습니다. ' +
            '수령 작업 제한을 유지합니다.'
        );

        return { outcome: 'failed' };

    } finally {

        // 18. 요청 잠금 해제
        pickupRequestRef.current = false;
        setPickupPending(false);
    }

}, [clearPickupRecovery]);

    // 이전 수령 성공 결과 초기화
    const handleClearPickupResult = useCallback(() => {

        // 요청 진행 중 또는 장애 복구 대기 중 초기화 차단
        if (
            pickupRequestRef.current ||
            pickupRecoveryRef.current !== null
        ) {
            return;
        }

        setPickupResult(null);

    }, []);

    // 예상하지 못한 수령 오류 발생 시 작업 제한
    const handleReportPickupUnknown = useCallback(() => {

        // 1. 이미 등록된 중요 오류가 있으면 유지
        if (pickupRecoveryRef.current !== null) {
            return;
        }

        // 2. 예상하지 못한 오류로 수령 작업 제한
        blockPickup(
            'unknown',
            '수령 처리 결과를 정확하게 확인할 수 없습니다. ' +
            '오류 원인과 해당 주문의 상태를 확인해 주세요.'
        );

    }, [blockPickup]);

    // 10. Page 컴포넌트로 전달
    return (
        <AdminShippingPage
            {...pageProps}
            orderDetail={orderDetail}
            orderLoading={orderLoading}
            orderError={orderError}
            onLookupOrder={handleLookupOrder}
            orderUpdating={orderUpdating}
            orderNotice={orderNotice}
            onUpdateOrderStatus={handleUpdateStatus}
            nextOrderStatus={NEXT_ORDER_STATUS[orderDetail?.status] ?? null}

            shippingRounds={shippingRounds}
            roundLoading={roundLoading}
            roundError={roundError}
            roundUpdating={roundUpdating}
            roundNotice={roundNotice}
            onLookupRounds={handleLookupRounds}
            onUpdateRoundStatus={handleUpdateRoundStatus}

            verificationResult={pickupResult}
            pickupSuccessCount={pickupSuccessCount}
            pickupRecovery={pickupRecovery}
            pickupRecoveryResult={pickupRecoveryResult}
            pickupRecoveryError={pickupRecoveryError}
            onRecoverPickupResult={handleRecoverPickupResult}
            pending={pickupPending}
            error={pickupError}
            onVerifyToken={handleVerifyToken}
            onClearPickupResult={handleClearPickupResult}
            onReportPickupUnknown={handleReportPickupUnknown}
        />
    );
}
