import { Facts } from '../../components/Shared.jsx'
import { EARN_RATE_PERCENT, expectedPoint, won } from '../utils/format.js'

// 오른쪽 "결제 금액" 상자 (장바구니·주문서 단계 공통)
// 금액은 전부 서버가 계산한 값을 그대로 보여줌. 프론트에서 다시 계산하지 않음
export default function PriceSummary({ itemsAmount, feeRate, totalAmount, children }) {
  const feeAmount = totalAmount - itemsAmount // 수수료 = 총액 - 빵값 (서버 계산 결과에서 거꾸로 구함)
  return (
    <aside className="cart-summary">
      <h2>결제 금액</h2>
      <Facts rows={[['빵값', won(itemsAmount)], [`배송 수수료 (${feeRate}%)`, won(feeAmount)]]} />
      <div className="spread checkout-total">
        <b>총 결제금액</b>
        <strong>{won(totalAmount)}</strong>
      </div>
      <p className="muted">5만원 이상 9%, 10만원 이상 6% 수수료 (시연용)</p>
      <div className="spread checkout-points">
        <span>적립 예정 포인트</span>
        <b>{expectedPoint(totalAmount).toLocaleString('ko-KR')} P</b>
      </div>
      <p className="muted">결제금액의 {EARN_RATE_PERCENT}% · 포인트 사용은 추후 제공 예정</p>
      {children}
    </aside>
  )
}
