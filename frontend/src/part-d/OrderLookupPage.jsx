import { useState } from 'react';
import { previewOrders, STATUS_LABELS, NORMAL_STEPS, money } from './previewData';
import PreviewQr from './PreviewQr.jsx';
import './partD.css';


const descriptions = {
  PENDING_PAYMENT: '결제 완료를 기다리고 있어요.',
  RECEIVED: '주문이 접수되었어요.',
  CONFIRMED: '배송 회차가 확정되었어요.',
  READY: '빵집에서 상품 준비를 마쳤어요.',
  DEPARTED: '상품이 서울역으로 이동 중이에요.',
  WAITING_PICKUP: '서울역에 도착했어요. QR로 수령하세요.',
  PICKED_UP: '상품 수령이 완료되었어요.',
  CANCELED: '취소된 주문이에요.',
  NOT_PICKED_UP: '수령 마감 시간이 지나 미수령 처리되었어요.',
};

function StatusTag({ status }) {
  return <span className={`obd-status obd-status--${status}`}>{STATUS_LABELS[status] ?? status}</span>;
}

// 화면용 모델과 콜백만 사용. API 구현은 별도 연동 단계에서 진행.
export default function OrderLookupPage({
  orders = previewOrders,
  initialOrderNumber = '',
  selectedOrderNumber,
  onSelectOrder,
  orderDetail,
  history = [],
  qrImageUrl,
  onRequestQr,
  canceling = false,
  onCancelOrder,
  loading = false,
  error = '',
  preview = true,
  guideHref,
}) {
  const [localSelected, setLocalSelected] = useState(initialOrderNumber);
  const [notice, setNotice] = useState('');
  const currentNumber = selectedOrderNumber ?? localSelected;
  const summary = orders.find((item) => item.orderNumber === currentNumber) ?? orders[0];
  // 다른 주문의 지연 응답이 화면에 섞이지 않도록 주문번호 확인.
  const order = orderDetail && summary && orderDetail.orderNumber === summary.orderNumber ? { ...summary, ...orderDetail } : summary;
  const stage = NORMAL_STEPS.indexOf(order?.status);
  const terminal = ['CANCELED', 'NOT_PICKED_UP', 'PENDING_PAYMENT'].includes(order?.status);

  function selectOrder(number) {
    setLocalSelected(number);
    setNotice('');
    onSelectOrder?.(number);
  }

  function requestCancel(number) {

      if (canceling || !onCancelOrder) {
          return;
      }

      const confirmed = window.confirm(
          '정말 주문을 취소하시겠습니까?'
      );

      if (!confirmed) {
          return;
      }

      onCancelOrder(number);
  }

  return (
    <main className="obd-part-d obd-order-page">
      <div className="obd-breadcrumb"><a href="/">홈</a> › <strong>주문조회</strong></div>
      <div className="obd-title-line">
        <h1>주문조회 <span>MY ORDERS</span></h1>
        <p>최근 주문 {orders.length}건{preview ? ' (시연용)' : ''}</p>
      </div>
      {error && <p className="obd-error" role="alert">{error}</p>}
      <div className="obd-order-columns">
        <section className="obd-order-list" aria-label="주문 목록">
          {!orders.length && <p className="obd-empty">조회할 주문이 없습니다.</p>}
          {orders.map((item) => (
            <button type="button" className={`obd-order-row ${order?.orderNumber === item.orderNumber ? 'is-selected' : ''}`} key={item.orderNumber} onClick={() => selectOrder(item.orderNumber)} aria-pressed={order?.orderNumber === item.orderNumber}>
              <div className="obd-order-row-top"><strong>{item.orderNumber}</strong><span>{item.date ?? '—'}</span></div>
              <div className="obd-order-product">{item.productName ?? '주문 상품'}</div>
              <div className="obd-order-row-bottom"><StatusTag status={item.status} /><strong>{money(item.totalPrice ?? item.totalAmount)}</strong></div>
            </button>
          ))}
        </section>
        <section className="obd-order-detail" id="pickup-qr" aria-label="주문 상세" aria-busy={loading}>
          {loading ? <p className="obd-empty">주문 정보를 불러오는 중입니다.</p> : order ? <>
            <div className="obd-detail-head"><h2>{order.orderNumber}</h2><p>{order.roundLabel ?? ''}</p></div>
            {terminal ? <div className="obd-terminal"><StatusTag status={order.status} /></div> : <ol className="obd-steps">
              {NORMAL_STEPS.map((step, i) => <li key={step} className={i === stage ? 'current' : i < stage ? 'done' : ''} aria-current={i === stage ? 'step' : undefined}>
                <span className="obd-step-bar" /><span>{STATUS_LABELS[step]}</span>
              </li>)}
            </ol>}
            <div className="obd-status-note"><strong>{STATUS_LABELS[order.status] ?? order.status}</strong> · {descriptions[order.status] ?? '주문 상태를 확인해 주세요.'}</div>
            {!preview && order.status === 'RECEIVED' && onCancelOrder && (
              <button type="button"  className="obd-button obd-cancel-button"  disabled={canceling}  onClick={() => requestCancel(order.orderNumber)}> 
              {canceling ? '취소 처리 중...' : '주문 취소'}
              </button>)}
            {order.status === 'WAITING_PICKUP' && <div className="obd-qr-panel">
              <div className="obd-qr-image">
                {qrImageUrl ? <img src={qrImageUrl} alt="상품 수령용 QR 코드" /> : preview ? <PreviewQr /> : <div className="obd-qr-placeholder">QR 이미지<br />발급 전</div>}
              </div>
              <div className="obd-qr-copy"><h3>서울역 픽업 QR</h3><p>직원에게 이 화면을 보여주세요.</p><p className="obd-muted">{preview ? '시연용 이미지예요 · 실제로 스캔되지 않아요 · 수령 장소 [확정 필요]' : '수령 장소 및 운영 안내를 확인해 주세요.'}</p>
                {!qrImageUrl && (!preview || onRequestQr) && <button type="button" className="obd-button" onClick={() => onRequestQr ? onRequestQr(order.orderNumber) : setNotice('아직 QR 발급 API가 연결되지 않았습니다.')}>QR 발급</button>}
                {notice && <p className="obd-muted" role="status">{notice}</p>}
              </div>
            </div>}
            <dl className="obd-detail-table">
              <div><dt>주문 상품</dt><dd>{Array.isArray(order.items) && order.items.length ? order.items.map((item, i) => <div key={i}>{item.bakeryName ? `${item.bakeryName} · ` : ''}{item.productName} × {item.quantity}</div>) : <>{order.productName ?? '—'}{order.quantity != null ? ` × ${order.quantity}` : ''}</>}</dd></div>
              <div><dt>결제금액</dt><dd>{money(order.totalPrice ?? order.totalAmount)}{preview ? ' (테스트 결제)' : ''}</dd></div>
              <div><dt>안내</dt><dd>기준 미달 · 미수령 처리 규칙은 {guideHref ? <a href={guideHref}>이용안내</a> : '이용안내'}를 확인해 주세요.</dd></div>
            </dl>
            {!!history.length && <section className="obd-history"><h3>상태 변경 이력</h3>{history.map((h, i) => <div key={i}><span>{STATUS_LABELS[h.nextStatus] ?? h.nextStatus}</span><span>{h.changedAt?.replace('T', ' ') ?? ''}</span></div>)}</section>}
          </> : <p className="obd-empty">주문을 선택해 주세요.</p>}
        </section>
      </div>
    </main>
  );
}
