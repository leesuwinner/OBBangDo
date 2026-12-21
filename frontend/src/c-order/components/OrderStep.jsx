import { useEffect, useRef, useState } from 'react'
import { ANONYMOUS, loadTossPayments } from '@tosspayments/tosspayments-sdk'
import { Facts } from '../../components/Shared.jsx'
import PriceSummary from './PriceSummary.jsx'
import { createOrder } from '../api/orderApi.js'
import client, { errorMessage } from '../api/client.js'
import { won } from '../utils/format.js'

// 토스 "주문서형·결제창형 연동 키"의 클라이언트 키 (.env.local의 VITE_TOSS_CLIENT_KEY)
// 시크릿 키는 절대 프론트에 두지 않음
const CLIENT_KEY = import.meta.env.VITE_TOSS_CLIENT_KEY

// [회차 통일] 임시 회차 1/2/3 대신 A의 회차 API(GET /api/rounds)에서 "모집 중이고 마감 전인" 회차만 보여줌
// 주문의 deliveryRoundId = A 회차 번호. D 배송 회차도 같은 번호로 만들어져 있음
const hhmm = (dateTime) => String(dateTime ?? '').slice(11, 16)   // '2026-12-18T14:00:00' → '14:00'
const mmdd = (date) => String(date ?? '').slice(5).replace('-', '/') // '2026-12-18' → '12/18'

function openRounds(list) {
  const now = Date.now()
  return list
    .filter((round) => round.status === 'OPEN' && new Date(round.deadlineAt).getTime() > now)
    .sort((a, b) => String(a.departureAt).localeCompare(String(b.departureAt)))
}

// 위젯 그리기·정리를 한 줄로 세워서 순서대로 실행하는 대기열
// 컴포넌트 밖(파일 전체에서 하나)에 둬서, 장바구니로 갔다가 다시 와도 옛 위젯 정리가 끝난 뒤에 새로 그림
let widgetQueue = Promise.resolve()

// 2단계: 주문서·결제
// 흐름: 결제하기 클릭 → 주문 생성(POST /api/orders) → 토스 결제창 → successUrl/failUrl로 돌아옴(3단계)
export default function OrderStep({ cart, onBack }) {
  const [rounds, setRounds] = useState([])        // [회차 통일] 고를 수 있는 A 회차
  const [roundsLoaded, setRoundsLoaded] = useState(false)
  const [roundId, setRoundId] = useState(null)
  const [widgetReady, setWidgetReady] = useState(false)
  const [error, setError] = useState(CLIENT_KEY ? '' : '토스 클라이언트 키가 없어요. frontend/.env.local에 VITE_TOSS_CLIENT_KEY를 넣어 주세요.')
  const [paying, setPaying] = useState(false)
  const widgetsRef = useRef(null)            // 토스 위젯 객체 (화면을 다시 그려도 유지)

  // [회차 통일] 회차 목록 불러오기. 첫 번째(가장 빠른) 회차를 기본으로 골라 둠
  useEffect(() => {
    let active = true
    client.get('/rounds')
      .then((res) => {
        if (!active) return
        const list = openRounds(res.data ?? [])
        setRounds(list)
        setRoundId(list[0]?.id ?? null)
      })
      .catch(() => { if (active) setRounds([]) })
      .finally(() => { if (active) setRoundsLoaded(true) })
    return () => { active = false }
  }, [])

  // 토스 결제위젯 그리기 + 화면을 벗어날 때 정리(destroy)
  // 토스 규칙: 한 페이지에 결제 UI를 두 개 그릴 수 없음 → 다시 그리기 전에 꼭 destroy()
  // 개발 모드(StrictMode)는 effect를 "실행 → 정리 → 다시 실행"으로 두 번 돌려서,
  // 그리기와 정리가 겹치지 않게 대기열(widgetQueue)에 차례로 넣음
  const totalAmount = cart.totalAmount
  useEffect(() => {
    if (!CLIENT_KEY) return
    let active = true        // 이 effect가 아직 살아 있는지 (정리되면 false)
    let methodsWidget = null // renderPaymentMethods()가 돌려준 결제수단 UI
    let agreementWidget = null // renderAgreement()가 돌려준 약관 UI

    widgetQueue = widgetQueue.then(async () => {
      if (!active) return // 그리기 전에 이미 정리됐으면(StrictMode 첫 실행) 그리지 않음
      try {
        const tossPayments = await loadTossPayments(CLIENT_KEY)
        // 비회원(ANONYMOUS)으로 시작. 회원별 고정 결제수단이 필요해지면 B와 customerKey(UUID) 방식 정하기
        const widgets = tossPayments.widgets({ customerKey: ANONYMOUS })
        await widgets.setAmount({ currency: 'KRW', value: totalAmount }) // 그리기 전에 금액부터 정해야 함
        const rendered = await Promise.all([
          widgets.renderPaymentMethods({ selector: '#payment-method', variantKey: 'DEFAULT' }),
          widgets.renderAgreement({ selector: '#agreement', variantKey: 'AGREEMENT' }),
        ])
        methodsWidget = rendered[0]
        agreementWidget = rendered[1]
        if (!active) return // 그리는 중에 화면을 벗어남 → 아래 정리 단계가 지움
        widgetsRef.current = widgets
        setWidgetReady(true)
      } catch (e) {
        if (active) setError(`결제창을 불러오지 못했어요: ${e.message}`)
      }
    })

    return () => {
      active = false
      widgetsRef.current = null
      // 그리기가 끝난 뒤에 지우도록 대기열 뒤에 붙임
      widgetQueue = widgetQueue
        .then(async () => {
          if (methodsWidget) await methodsWidget.destroy()
          if (agreementWidget) await agreementWidget.destroy()
        })
        .catch(() => {}) // 지우다 실패해도 다음 그리기는 계속
    }
  }, [totalAmount])

  async function handlePay() {
    if (!roundId) { setError('수령 회차를 골라 주세요.'); return }
    setPaying(true)
    setError('')
    try {
      // 1. 주문 생성. 금액은 서버가 장바구니로 다시 계산함 (프론트 금액을 믿지 않음)
      //    포인트 사용은 "추후 제공"이라 0으로 보냄
      const order = await createOrder(roundId, 0)

      // 2. 결제창 금액을 서버가 정한 결제 금액으로 맞춤 (서버 승인 때 이 금액과 비교함)
      await widgetsRef.current.setAmount({ currency: 'KRW', value: order.payAmount })

      // 3. 토스 결제창 열기. 끝나면 successUrl 또는 failUrl로 페이지가 이동함
      await widgetsRef.current.requestPayment({
        orderId: order.orderNo,
        orderName: order.orderName,
        successUrl: `${window.location.origin}/cart?step=success`,
        failUrl: `${window.location.origin}/cart?step=fail`,
      })
    } catch (e) {
      // 서버 에러(품절 등)이거나 결제창을 띄우지 못한 경우
      setError(e.response ? errorMessage(e) : e.message)
      setPaying(false)
    }
  }

  return (
    <div className="two-columns cart-columns">
      <section className="pane stack">
        <h2>주문서</h2>

        <div>
          <h3 className="sub-head">수령 회차</h3>
          <div className="round-options">
            {rounds.map((round) => (
              <button key={round.id} type="button" aria-pressed={round.id === roundId}
                      onClick={() => setRoundId(round.id)}>
                <b>{mmdd(round.deliveryDate)} {hhmm(round.departureAt)}</b>
                <span>{round.bakery?.name ?? '대전'} 출발 · 마감 {hhmm(round.deadlineAt)}</span>
              </button>
            ))}
          </div>
          {roundsLoaded && rounds.length === 0 && <p className="action-notice">지금 주문할 수 있는 회차가 없어요. 관리자 화면에서 회차를 먼저 만들어 주세요.</p>}
          <p className="muted">회차가 확정된 뒤에는 직접 취소할 수 없어요.</p>
        </div>

        <div>
          <h3 className="sub-head">주문 상품</h3>
          <Facts rows={[
            ...cart.items.map((item) => [`${item.productName} × ${item.quantity}`, won(item.totalPrice)]),
            ['수령 장소', '서울역 픽업 (QR)'],
          ]} />
        </div>

        <div>
          <h3 className="sub-head">결제 수단</h3>
          {/* 토스 위젯이 이 두 칸 안에 결제수단·약관 UI를 그려 넣음 */}
          <div id="payment-method" />
          <div id="agreement" />
          {!widgetReady && !error && <p className="muted">결제창을 불러오는 중이에요…</p>}
        </div>
      </section>

      <PriceSummary itemsAmount={cart.itemsAmount} feeRate={cart.feeRate} totalAmount={cart.totalAmount}>
        {error && <p className="action-notice">{error}</p>}
        <button type="button" className="btn primary wide" disabled={!widgetReady || paying || !roundId} onClick={handlePay}>
          {paying ? '결제창 여는 중…' : `${won(cart.totalAmount)} 결제하기`}
        </button>
        <button type="button" className="text-button" disabled={paying} onClick={onBack}>
          장바구니로 돌아가기
        </button>
      </PriceSummary>
    </div>
  )
}
