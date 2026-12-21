import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { Facts } from '../../components/Shared.jsx'
import { confirmPayment, recordPaymentFail } from '../api/paymentApi.js'
import { getOrder } from '../api/orderApi.js'
import { errorMessage } from '../api/client.js'
import { shortDateTime, won } from '../utils/format.js'

// 3단계: 주문완료
// 토스 결제창이 끝나면 이 페이지로 돌아옴
//   성공: /cart?step=success&paymentKey=...&orderId=...&amount=...
//   실패: /cart?step=fail&code=...&message=...&orderId=...
export default function CompleteStep({ params, onRetry }) {
  const isSuccess = params.get('step') === 'success'
  const [state, setState] = useState({ loading: true })
  const calledRef = useRef(false) // 개발 모드에서 승인 API가 두 번 불리지 않게 (서버도 막지만 한 번만 부르는 게 맞음)

  useEffect(() => {
    if (calledRef.current) return
    calledRef.current = true

    async function handleSuccess() {
      try {
        const result = await confirmPayment({
          paymentKey: params.get('paymentKey'),
          orderId: params.get('orderId'),
          amount: params.get('amount'),
        })
        if (!result.success) {
          setState({ loading: false, failed: true, message: result.message })
          return
        }
        const order = await getOrder(result.orderNo)
        setState({ loading: false, result, order })
      } catch (e) {
        setState({ loading: false, failed: true, message: errorMessage(e) })
      }
    }

    async function handleFail() {
      const code = params.get('code')
      const message = code === 'PAY_PROCESS_CANCELED' ? '결제를 취소했어요.' : params.get('message')
      try {
        if (params.get('orderId')) {
          await recordPaymentFail({ orderId: params.get('orderId'), code, message: params.get('message') })
        }
      } catch {
        // 실패 기록이 안 돼도 화면 안내는 그대로 보여줌
      }
      setState({ loading: false, failed: true, message })
    }

    if (isSuccess) handleSuccess()
    else handleFail()
  }, [isSuccess, params])

  if (state.loading) {
    return <section className="pane order-done"><p>결제를 확인하는 중이에요…</p></section>
  }

  if (state.failed) {
    return (
      <section className="pane order-done obc-done">
        <h2>결제가 완료되지 않았어요</h2>
        <p>{state.message}</p>
        <p className="muted">장바구니는 그대로 남아 있어요. 다시 결제할 수 있어요.</p>
        <div className="button-row">
          <button type="button" className="btn primary" onClick={onRetry}>장바구니로 돌아가기</button>
        </div>
      </section>
    )
  }

  const { result, order } = state
  return (
    <section className="pane order-done obc-done">
      <h2>주문이 완료됐어요</h2>
      <p>회차가 확정되면 빵집이 준비를 시작해요. 서울역 도착 후 QR로 수령하세요.</p>
      <Facts rows={[
        ['주문번호', result.orderNo],
        ['주문 상품', order.items.map((item) => `${item.productName} × ${item.quantity}`).join(', ')],
        ['결제금액', `${won(result.amount)} (테스트 결제)`],
        ['결제수단', result.method],
        ['승인 시각', shortDateTime(result.approvedAt)],
        ['주문 상태', order.statusDescription],
      ]} />
      <div className="button-row">
        {/* TODO(병합): D의 주문조회 주소 확인 (D는 /orders?order=주문번호) */}
        <Link to={`/orders?order=${result.orderNo}`} className="btn primary">주문조회 보기</Link>
        <Link to="/" className="btn">쇼핑 계속하기</Link>
      </div>
    </section>
  )
}
