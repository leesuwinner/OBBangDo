// 숫자 → "12,345원"
export const won = (value) => `${Number(value ?? 0).toLocaleString('ko-KR')}원`

// "2026-12-09T13:10:00" → "12-09 13:10"
export const shortDateTime = (value) => {
  if (!value) return ''
  const [date, time] = String(value).split('T')
  return `${date.slice(5)} ${time ? time.slice(0, 5) : ''}`.trim()
}

// 포인트 적립률(%). 백엔드 OrderService.EARN_RATE_PERCENT와 같은 값으로 맞출 것
export const EARN_RATE_PERCENT = 5

// 적립 예정 포인트: 결제금액의 5% (소수점 버림, 백엔드 계산식과 같음)
// 장바구니·주문서 화면은 주문 전이라 백엔드 값이 없어서 여기서 미리 계산해 보여줌
export const expectedPoint = (payAmount) => Math.floor(Number(payAmount ?? 0) * EARN_RATE_PERCENT / 100)

// 주문 상태 → 배지 색 (D 프로젝트의 Badge tone: navy, rust, green, muted)
export const STATUS_TONE = {
  PENDING_PAYMENT: 'muted',
  RECEIVED: 'navy',
  CONFIRMED: 'navy',
  READY: 'navy',
  DEPARTED: 'rust',
  WAITING_PICKUP: 'rust',
  PICKED_UP: 'green',
  CANCELED: 'muted',
  NOT_PICKED_UP: 'muted',
}
