import { useState, useCallback } from 'react';
import { STATUS_LABELS } from './previewData';
import QrScanner from './QrScanner.jsx';
import './partD.css';

const labels = { READY: '빵집 준비완료로 변경', DEPARTED: '서울 출발로 변경', WAITING_PICKUP: '픽업 대기로 변경' };
const orderStatusLabels = { CONFIRMED: '회차 확정으로 변경', READY: '빵집 준비완료로 변경', DEPARTED: '서울 출발로 변경', WAITING_PICKUP: '픽업 대기로 변경'};

// 수령 시간 표시 형식 변환
function formatPickedUpAt(value) {

    if (!value) {
        return '-';
    }

    return value.replace('T', ' ').slice(0, 19);
}

export default function AdminShippingPage({
    onVerifyToken,
    onClearPickupResult,
    onReportPickupUnknown,
    verificationResult,
    pickupSuccessCount=0,
    pickupRecovery = null,
    pickupRecoveryResult = null,
    pickupRecoveryError = '',
    onRecoverPickupResult,
    pending = false,
    error = '',

    // 개별 주문 관리 Props
    orderDetail = null,
    orderLoading = false,
    orderError = '',
    onLookupOrder,
    orderUpdating = false,
    orderNotice = '',
    onUpdateOrderStatus,
    nextOrderStatus = null,

    // 배송 회차 관리 Props
    shippingRounds = [],
    roundLoading = false,
    roundError = '',
    roundUpdating = null,
    roundNotice = '',
    onLookupRounds,
    onUpdateRoundStatus
}) {
    const [token, setToken] = useState('');
    const [orderNumber, setOrderNumber] = useState('');
    const [cameraOpen, setCameraOpen] = useState(false);
    // QR 수령 처리 모드
    const [pickupMode, setPickupMode] = useState('auto');
    // 카메라 오류 상태 관리
    const [cameraError, setCameraError] = useState(null);


    const orderBusy = orderLoading || orderUpdating;
    const roundBusy = roundLoading || roundUpdating !== null;
    const pickupBusy = pending;

    const shippingBusy = 
        orderBusy || 
        roundBusy || 
        pickupBusy ||
        cameraOpen;

    // 중요 오류 발생에 따른 수령 제한 여부
    const pickupBlocked = pickupRecovery !== null;

    // QR 수령 관련 UI 비활성화 여부
    const pickupControlsDisabled = shippingBusy || pickupBlocked;

    // 수령 결과 복구 조회 버튼 활성화 여부
    const canRequestPickupRecovery =
        pickupRecovery?.canRecover === true &&
        !shippingBusy &&
        typeof onRecoverPickupResult === 'function';

    // 수령 결과 복구 조회 요청
    async function handlePickupRecovery() {

        if (!canRequestPickupRecovery) {
            return;
        }

        const response = await onRecoverPickupResult();

        // 복구 및 배송 회차 동기화가 모두 완료된 경우
        if (response?.outcome === 'recovered') {

            // 복구된 중요 카메라 오류 제거
            setCameraError(previousError =>

                ['uncertain', 'auth', 'unknown']
                    .includes(previousError?.kind)
                    ? null
                    : previousError
            );

            // 이전 수령 대상 QR 토큰 입력값 초기화
            setToken('');
        }
    }
    
    const isLookupOrderMatched =
        orderDetail !== null &&
    orderNumber.trim() === orderDetail.orderNumber;



function handleOrderSearch(event) {

    // 1. form 기본 동작 방지
    event.preventDefault();

    // 2. 요청 진행 중이거나 조회 함수가 없으면 차단
    if (shippingBusy || !onLookupOrder) {
        return;
    }

    // 3. Container에 주문번호 전달
    onLookupOrder(orderNumber);
}


function handleOrderStatusChange() {
    // 1. 요청 가능 여부 검증    
    if (
        shippingBusy ||
        !orderDetail ||
        !nextOrderStatus ||
        !onUpdateOrderStatus ||
        !isLookupOrderMatched
    ) {
        return;
    }


    // 2. 현재 상태 및 변경할 상태의 한글명 조회
    const currentLabel = STATUS_LABELS[orderDetail.status] ?? orderDetail.status;

    const nextLabel = STATUS_LABELS[nextOrderStatus] ?? nextOrderStatus;

    // 3. 관리자에게 변경 여부 확인
    const confirmed = window.confirm(
        `주문번호: ${orderDetail.orderNumber}\n` +
        `${currentLabel} → ${nextLabel}\n` +
        '주문 상태를 변경하시겠습니까?'
    );

    // 4. 취소 버튼을 누른 경우 요청 차단
    if (!confirmed) {
        return;
    }

    // 5. Container 상태 변경 함수 호출
    onUpdateOrderStatus(nextOrderStatus);
}

  function handleRound(round, nextStatus) {
    // 1. 상태 변경 가능 여부 검증
    if (
        shippingBusy ||
        !onUpdateRoundStatus ||
        !round.nextStatus ||
        round.nextStatus !== nextStatus
    ) {
        return;
    }

    // 2. 현재 상태 및 변경할 상태의 한글명 조회
    const currentLabel =
        STATUS_LABELS[round.commonStatus] ?? round.commonStatus;

    const nextLabel =
        STATUS_LABELS[nextStatus] ?? nextStatus;

    // 3. 관리자에게 일괄 변경 여부 확인
    const confirmed = window.confirm(
        `배송 회차: #${round.id}\n` +
        `대상 주문: ${round.orderCount}건\n` +
        `${currentLabel} → ${nextLabel}\n` +
        '해당 회차의 주문 상태를 일괄 변경하시겠습니까?'
    );

    // 4. 취소 시 요청 차단
    if (!confirmed) {
        return;
    }

    // 5. Container의 일괄 상태 변경 함수 호출
    onUpdateRoundStatus(round.id, nextStatus);
}

// 배송 회차 조회 및 동기화 오류 복구
async function handleLookupShippingRounds() {

    // 1. 요청 가능 여부 검증
    if (shippingBusy || !onLookupRounds) {
        return;
    }

    // 2. 배송 회차 조회 결과 확인
    const succeeded = await onLookupRounds();

    // 3. 조회 실패 시 기존 경고 유지
    if (succeeded !== true) {
        return;
    }

    // 4. 배송 회차 동기화 오류만 초기화
    setCameraError(previousError =>
        previousError?.kind === 'round-sync'
            ? null
            : previousError
    );
}

// 일시적인 카메라 오류만 초기화
function clearTemporaryCameraError() {

    setCameraError(previousError =>
        previousError?.kind === 'temporary'
            ? null
            : previousError
    );
}




// QR 수령 처리 모드 변경
function handlePickupModeChange(event) {

    // 1. 요청 또는 카메라 실행 중 변경 차단
    if (pickupControlsDisabled) {
        return;
    }

    // 2. 선택한 수령 모드 조회
    const nextMode = event.target.value;

    // 3. 허용된 모드 검증
    if (nextMode !== 'auto' && nextMode !== 'manual') {
        return;
    }

    // 4. 동일한 모드 변경 방지
    if (nextMode === pickupMode) {
        return;
    }

    // 5. 수령 모드 변경
    setPickupMode(nextMode);

    // 6. 이전 QR 토큰 초기화
    setToken('');

    // 7. 이전 수령 성공 결과 초기화
    onClearPickupResult?.();

    // 8. 일시적인 카메라 오류 초기화
    clearTemporaryCameraError();
}

async function handleVerify(event) {

    // 1. form 기본 동작 방지
    event.preventDefault();

    // 2. 요청 가능 여부 검증
    if (pickupControlsDisabled || !onVerifyToken) {
        return;
    }

    // 3. 일시적인 카메라 오류 초기화
    clearTemporaryCameraError();

    try {

        // 4. 수령 처리 결과 대기
        await onVerifyToken(token.trim());

    } catch {

        // 5. 예상하지 못한 오류 중앙 보고
        onReportPickupUnknown?.();

    }
}

const handleScannedToken = useCallback(async (value) => {

    const scannedToken = value.trim();

    // 1. QR 토큰 입력창에 반영
    setToken(scannedToken);

    // 2. 빈 토큰 검증
    if (!scannedToken) {
        onClearPickupResult?.();

        return { outcome: 'invalid' };
    }

    // 3. 수령 처리 함수 연결 여부 확인
    if (!onVerifyToken) {
        return { outcome: 'unavailable' };
    }

    // 4. 수동 수령 모드
    if (pickupMode === 'manual') {

        // 이전 고객의 수령 결과 초기화
        onClearPickupResult?.();

        // API 호출 없이 수령 준비 상태 반환
        return { outcome: 'manual-ready' };
    }

    // 5. 자동 수령 모드
    return await onVerifyToken(scannedToken);

}, [onVerifyToken, onClearPickupResult, pickupMode]);

  return (
    <main className="obd-part-d obd-admin-page">
      <div className="obd-title-line"><h1>배송 · QR 처리 <span>SHIPPING &amp; PICKUP</span></h1><p>회차별 상태 변경과 QR 수령 확인</p></div>
      <section className="obd-order-management">
          <div className="obd-title-line">
              <h2> 개별 주문 관리 <span> ORDER MANAGEMENT</span> </h2>
          </div>
          <form onSubmit={handleOrderSearch}>
              <label htmlFor="obd-admin-order-number">
                  주문번호
              </label>
              <div className="obd-token-input">
                  <input id="obd-admin-order-number" value={orderNumber} onChange={event => setOrderNumber(event.target.value)} placeholder="주문번호를 입력해 주세요." autoComplete="off" disabled={shippingBusy}/>
                  <button type="submit" className="obd-button" disabled={shippingBusy || !onLookupOrder}>
                      {orderLoading ? '조회 중...' : '주문 조회'}
                  </button>
              </div>

              {orderLoading && (
                      <p className="obd-muted" role="status">
                          주문 정보를 조회하고 있습니다...
                      </p>
                  )}

              {orderError && (
                  <p className="obd-admin-order-error" role="alert">
                      {orderError}
                  </p>
              )}

              {orderNotice && (
                  <p className="obd-admin-order-notice" role="status">
                      {orderNotice}
                  </p>
              )}

          </form>
          {orderDetail && (
              <article className="obd-admin-order-detail">
                  <h3>{orderDetail.orderNumber}</h3>
                  <dl className="obd-admin-order-info">
                      <div>
                          <dt>상품명</dt>
                          <dd>{orderDetail.productName}</dd>
                      </div>
                      <div>
                          <dt>주문 수량</dt>
                          <dd>{orderDetail.quantity}개</dd>
                      </div>
                      <div>
                          <dt>결제금액</dt>
                          <dd> {orderDetail.totalPrice.toLocaleString('ko-KR')}원 </dd>
                      </div>
                      <div>
                          <dt>현재 주문 상태</dt>
                          <dd>
                              <span className={`obd-status obd-status--${orderDetail.status}`}>
                                  {STATUS_LABELS[orderDetail.status] ?? orderDetail.status}
                              </span>
                          </dd>
                      </div>
                  </dl>


                  {!isLookupOrderMatched && (
                      <p className="obd-admin-order-error" role="status">
                          입력한 주문번호가 변경되었습니다.
                          주문을 다시 조회해 주세요.
                      </p>
                  )}


                  <div className="obd-admin-order-actions">
                      {nextOrderStatus ? 
                          ( <button type="button" className="obd-button" disabled={shippingBusy || !onUpdateOrderStatus || !isLookupOrderMatched} onClick={handleOrderStatusChange} >
                              {orderUpdating ? '변경 중...' : orderStatusLabels[nextOrderStatus] ?? `다음 상태로 변경 (${nextOrderStatus})`}
                          </button> ) 
                          :
                          (
                          <p className="obd-muted">
                              개별 상태 변경으로 진행할 수 있는
                              다음 단계가 없습니다.
                          </p> )}
                  </div>
              </article>
          )}
      </section>
      <section className="obd-round-list" aria-label="배송 회차 목록">
        <div className="obd-title-line">
            <h2> 배송 회차 관리 <span>DELIVERY ROUNDS</span> </h2>
            <button
                type="button"
                className="obd-button"
                disabled={shippingBusy || !onLookupRounds}
                onClick={handleLookupShippingRounds}
            >
                {roundLoading ? '조회 중...' : '배송 회차 조회'}
            </button>
        </div>
        {/* 배송 회차 조회 중 */}
        {roundLoading && (
            <p className="obd-muted" role="status">
                배송 회차 목록을 조회하고 있습니다...
            </p>
        )}

        {/* 배송 회차 오류 메시지 */}
        {roundError && (
            <p className="obd-admin-order-error" role="alert">
                {roundError}
            </p>
        )}

        {/* 배송 회차 성공 메시지 */}
        {roundNotice && (
            <p className="obd-admin-order-notice" role="status">
                {roundNotice}
            </p>
        )}

        {/* 배송 회차 목록이 비어 있는 경우 */}
        {!shippingBusy && !roundError && shippingRounds.length === 0 && (
            <p className="obd-empty">
                표시할 배송 회차가 없습니다.
                배송 회차 조회 버튼을 눌러 주세요.
            </p>
        )}

{shippingRounds.map((round) => {
    // 1. 백엔드에서 전달한 상태 정보
    const currentStatus = round.commonStatus;
    const next = round.nextStatus;

    // 2. 현재 상태 표시 문구
    const currentLabel =
        round.orderCount === 0
            ? '주문 없음'
            : currentStatus
                ? STATUS_LABELS[currentStatus] ?? currentStatus
                : '혼합 상태';

    return (
        <article className="obd-round-card" key={round.id}>
                    <div>
                        <h2>
                            {round.departureDate} {round.departureTime}
                            {' · '}회차 #{round.id}
                        </h2>

                        <p> 주문 {round.orderCount}건 </p>

                        <p> 수령 마감: {round.pickupDeadline} </p>

                        <span
                            className={
                                currentStatus
                                    ? `obd-status obd-status--${currentStatus}`
                                    : 'obd-status'
                            }
                        >
                            {currentLabel}
                        </span>
                    </div>

                    {next ? (
                        <button
                            type="button"
                            className="obd-button"
                            disabled={shippingBusy || !onUpdateRoundStatus}
                            onClick={() => handleRound(round, next)}
                        >
                            {roundUpdating === round.id
                                ? '변경 중...'
                                : labels[next] ?? `상태 변경 (${next})`}
                        </button>
                    ) : (
                        <strong className="obd-round-final"> 상태 변경 불가 </strong>
                    )}
                </article>
            );
        })}
      </section>
      <p className="obd-muted obd-round-help">회차별 상태 변경: 회차 확정 → 빵집 준비완료 → 서울 출발 → 픽업 대기. 현재 일괄 변경 API는 서울 출발 및 픽업 대기만 지원합니다.</p>
      <section className="obd-verify-section">
            <div className="obd-title-line">
                <h2> QR 수령 확인 <span>PICKUP</span> </h2>
            </div>

            {/* 현재 작업의 누적 수령 성공 건수 */}
            <div className="obd-pickup-counter">

                <p className="obd-pickup-counter-title">
                    이번 작업 수령 완료
                </p>

                <div
                    className="obd-pickup-counter-value"
                    role="status"
                    aria-atomic="true"
                >
                    <strong>
                        {pickupSuccessCount.toLocaleString('ko-KR')}
                    </strong>

                    <span>건</span>
                </div>

                <p className="obd-pickup-counter-description">
                    현재 화면에서 수령 성공이 확인된 주문 건수입니다.
                </p>
            </div>

            {/* 중요 오류 발생에 따른 수령 작업 제한 */}
            {pickupRecovery && (
                <div className="obd-pickup-recovery">

                    <strong role="alert">
                        수령 작업 제한
                    </strong>

                    <p>{pickupRecovery.message}</p>

                    {/* 복구 대상이 존재하는 경우 */}
                    {pickupRecovery.canRecover && (
                        <button
                            type="button"
                            className="obd-button"
                            onClick={handlePickupRecovery}
                            disabled={!canRequestPickupRecovery}
                        >
                            {pending
                                ? '복구 조회 중...'
                                : '수령 결과 복구 조회'}
                        </button>
                    )}

                    {/* 복구 대상을 확인할 수 없는 경우 */}
                    {!pickupRecovery.canRecover &&
                        pickupRecovery.kind !== 'round-sync' && (
                            <p>
                                복구 대상 수령 기록을 특정할 수 없습니다.
                                관리자 확인이 필요합니다.
                            </p>
                    )}

                    {/* 복구 조회 오류 */}
                    {pickupRecoveryError && (
                        <p
                            className="obd-admin-order-error"
                            role="alert"
                        >
                            {pickupRecoveryError}
                        </p>
                    )}

                    {/* 복구 조회 결과 */}
                    {pickupRecoveryResult && (
                        <div
                            className="obd-pickup-recovery-result"
                            role="status"
                        >

                            <strong>복구 조회 결과</strong>

                            <p>
                                주문번호 :
                                {' '}
                                {pickupRecoveryResult.orderNumber}
                            </p>

                            <p>
                                주문 상태 :
                                {' '}
                                {pickupRecoveryResult.orderStatus === 'PICKED_UP'
                                    ? '수령 완료'
                                    : pickupRecoveryResult.orderStatus === 'WAITING_PICKUP'
                                        ? '픽업 대기'
                                        : pickupRecoveryResult.orderStatus}
                            </p>

                            <p>
                                토큰 사용 :
                                {' '}
                                {pickupRecoveryResult.tokenUsed
                                    ? '사용 완료'
                                    : '미사용'}
                            </p>

                            <p>
                                토큰 사용 시간 :
                                {' '}
                                {pickupRecoveryResult.tokenUsedAt
                                    ? pickupRecoveryResult.tokenUsedAt.replace('T', ' ')
                                    : '-'}
                            </p>

                            <p>
                                수령 완료 이력 :
                                {' '}
                                {pickupRecoveryResult.pickupHistoryCount}건
                            </p>

                            {pickupRecoveryResult.recoveryStatus ===
                                'CONFIRMED_PICKED_UP' ? (

                                <p>
                                    서버의 수령 완료 기록이 확인되었습니다.
                                    배송 회차 동기화 전까지
                                    수령 작업 제한을 유지합니다.
                                </p>

                            ) : (

                                <p>
                                    수령 결과를 확정할 수 없습니다.
                                    추가 수령 작업을 중단하고
                                    해당 주문의 상태를 확인해 주세요.
                                </p>

                            )}

                        </div>
                    )}

                </div>
            )}

            {/* QR 수령 처리 방식 선택 */}
            <fieldset
                className="obd-pickup-mode"
                disabled={pickupControlsDisabled}
            >
                <legend>수령 처리 방식</legend>

                <label>
                    <input
                        type="radio"
                        name="pickupMode"
                        value="auto"
                        checked={pickupMode === 'auto'}
                        onChange={handlePickupModeChange}
                    />

                    자동 수령
                </label>

                <label>
                    <input
                        type="radio"
                        name="pickupMode"
                        value="manual"
                        checked={pickupMode === 'manual'}
                        onChange={handlePickupModeChange}
                    />

                    수동 수령
                </label>

                <p className="obd-muted">
                    {pickupMode === 'auto'
                        ? 'QR 인식 즉시 상품 수령 처리가 진행됩니다.'
                        : 'QR 인식 후 수령 확인 버튼을 눌러 처리합니다.'}
                </p>

            </fieldset>

            <div className="obd-verify-columns">
                <form onSubmit={handleVerify}>
                    <label htmlFor="obd-pickup-token"> QR 인증 토큰 </label>

                    <div className="obd-token-input">
                        <input
                            id="obd-pickup-token"
                            value={token}
                            onChange={event => setToken(event.target.value)}
                            placeholder="QR 인증 토큰을 입력해 주세요."
                            autoComplete="off"
                            disabled={pickupControlsDisabled}
                        />
                        <button
                            type="submit"
                            className="obd-button"
                            disabled={pickupControlsDisabled || !onVerifyToken}
                        >
                            {pending ? '처리 중...' : '수령 확인'}
                        </button>
                    </div>

                    <p className="obd-muted">
                        QR 코드에서 추출한 인증 토큰으로 상품 수령을 확인합니다.
                    </p>
                </form>

                <div
                    className="obd-verify-result"
                    role="status"
                    aria-live="polite"
                >
                    {pending ? (

                        <p className="obd-muted">
                            상품 수령 처리를 진행하고 있습니다...
                        </p>

                    ) : error ? (

                        <p className="obd-admin-order-error">
                            {error}
                        </p>

                    ) : verificationResult ? (

                        <div className="obd-pickup-success">

                            {/* 1. 수령 성공 메시지 */}
                            <p className="obd-admin-order-notice">
                                {verificationResult.message}
                            </p>

                            <p className="obd-pickup-result-caption">
                                최근 수령 완료 주문
                            </p>

                            {/* 2. 전달 상품명 */}
                            <div className="obd-pickup-product">
                                <span>전달 상품</span>

                                <strong>
                                    {verificationResult.productName ?? '-'}
                                </strong>
                            </div>

                            {/* 3. 전달 수량 */}
                            <div className="obd-pickup-quantity">
                                <span>전달 수량</span>

                                <strong>
                                    {verificationResult.quantity != null
                                        ? `${verificationResult.quantity}개`
                                        : '-'}
                                </strong>
                            </div>

                            {/* 4. 수령 상세 정보 */}
                            <dl className="obd-pickup-detail">

                                <dt>주문번호</dt>
                                <dd>
                                    {verificationResult.orderNumber ?? '-'}
                                </dd>

                                <dt>주문 상태</dt>
                                <dd>
                                    {STATUS_LABELS[verificationResult.status]
                                        ?? verificationResult.status
                                        ?? '-'}
                                </dd>

                                <dt>수령 시간</dt>
                                <dd>
                                    {formatPickedUpAt(
                                        verificationResult.pickedUpAt
                                    )}
                                </dd>

                            </dl>

                        </div>

                    ) : (

                        <p className="obd-muted">
                            QR 토큰을 입력하고 수령 확인 버튼을 눌러 주세요.
                        </p>

                    )}

                </div>

            </div>

            <p className="obd-muted">
                {pickupMode === 'auto'
                    ? '카메라로 QR 코드를 스캔하면 상품 수령 처리가 자동으로 진행됩니다.'
                    : 'QR 코드를 스캔한 후 수령 확인 버튼을 눌러 주세요.'}
            </p>

            <QrScanner
                onDetected={handleScannedToken}
                onReportPickupUnknown={onReportPickupUnknown}
                cameraOpen={cameraOpen}
                setCameraOpen={setCameraOpen}
                cameraError={cameraError}
                setCameraError={setCameraError}
                disabled={
                    orderBusy ||
                    roundBusy ||
                    pickupBusy ||
                    pickupBlocked
                }
            />

        </section>
    </main>
  );
}
