const STEPS = ['장바구니', '주문서·결제', '주문완료']

// 1 장바구니 → 2 주문서·결제 → 3 주문완료 표시
// 현재 단계는 aria-current로 표시 (D 스타일의 .checkout-steps가 이 값으로 색을 바꿈)
export default function StepIndicator({ current }) {
  return (
    <ol className="checkout-steps">
      {STEPS.map((label, index) => (
        <li key={label} aria-current={index + 1 === current ? 'step' : undefined}>
          <b>{index + 1}</b>
          {label}
        </li>
      ))}
    </ol>
  )
}
