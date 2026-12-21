import { useEffect, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { Page } from '../../components/Shared.jsx'
import StepIndicator from '../components/StepIndicator.jsx'
import CartStep from '../components/CartStep.jsx'
import OrderStep from '../components/OrderStep.jsx'
import CompleteStep from '../components/CompleteStep.jsx'
import { changeQuantity, getCart, removeCartItem } from '../api/cartApi.js'
import { errorMessage } from '../api/client.js'

// 장바구니·주문서·결제 페이지 (/cart)
// 단계는 주소의 ?step= 값으로 정함 → 새로고침해도 같은 단계가 유지되고, 토스가 돌려보낼 때도 이 값을 씀
//   (없음) = 1 장바구니, order = 2 주문서·결제, success·fail = 3 주문완료
export default function CheckoutPage({ setCartCount }) {
  const [params, setParams] = useSearchParams()
  const step = params.get('step')
  const currentStep = step === 'success' || step === 'fail' ? 3 : (step === 'order' || step === 'checkout') ? 2 : 1

  const [cart, setCart] = useState(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  // 1·2단계에서만 장바구니를 불러옴 (3단계는 결제 결과만 보여줌)
  useEffect(() => {
    if (currentStep === 3) return
    getCart()
      .then(setCart)
      .catch((e) => setError(errorMessage(e)))
  }, [currentStep])

  // 장바구니가 바뀌면 헤더 숫자도 같이 바꿈
  useEffect(() => {
    if (!cart || !setCartCount) return
    setCartCount(cart.items.reduce((sum, item) => sum + item.quantity, 0))
  }, [cart, setCartCount])

  // 장바구니를 바꾸는 API는 모두 "바뀐 장바구니 전체"를 돌려주니까, 받은 값으로 화면을 통째로 갈아끼움
  async function updateCart(request) {
    setBusy(true)
    setError('')
    try {
      setCart(await request())
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <Page title="장바구니 · 주문서 · 결제" english="CART & CHECKOUT" note="테스트 결제 · 실제 청구 없음">
      <StepIndicator current={currentStep} />

      {error && <p className="action-notice">{error}</p>}

      {currentStep === 3 && <CompleteStep params={params} onRetry={() => setParams({})} />}

      {currentStep !== 3 && !cart && !error && <p className="muted">장바구니를 불러오는 중이에요…</p>}

      {currentStep === 1 && cart && (
        <CartStep
          cart={cart}
          busy={busy}
          onChangeQuantity={(id, quantity) => updateCart(() => changeQuantity(id, quantity))}
          onRemove={(id) => updateCart(() => removeCartItem(id))}
          onNext={() => setParams({ step: 'order' })}
        />
      )}

      {currentStep === 2 && cart && (
        cart.items.length === 0
          ? <div className="empty-panel">장바구니가 비었어요. <a href="/catalog">상품 보러 가기 →</a></div>
          : <OrderStep cart={cart} onBack={() => setParams({})} />
      )}
    </Page>
  )
}
