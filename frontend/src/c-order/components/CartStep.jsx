import { Art } from '../../components/Shared.jsx'
import PriceSummary from './PriceSummary.jsx'
import { won } from '../utils/format.js'

// 1단계: 장바구니
export default function CartStep({ cart, busy, onChangeQuantity, onRemove, onNext }) {
  return (
    <div className="two-columns cart-columns">
      <section className="cart-list" aria-label="장바구니 상품">
        {cart.items.length === 0 && (
          // TODO(병합): A의 전체 카테고리 주소 확인
          <div className="empty-panel">장바구니가 비었어요. <a href="/catalog">상품 보러 가기 →</a></div>
        )}
        {cart.items.map((item) => (
          <article className="cart-item" key={item.cartItemId}>
            {/* TODO(병합): 응답에 상품 이미지 주소가 생기면 <img>로 교체 */}
            <Art tone="cream" label="상품 사진" />
            <div>
              {/* 빵집 이름·회차는 아직 API에 없음 → 생기면 표시 */}
              {item.bakeryName && <p className="muted">{item.bakeryName}</p>}
              <h2>{item.productName}</h2>
              <b>{won(item.productPrice)}</b>
            </div>
            <div>
              {/* 1개에서 더 줄이려면 삭제를 누르게 함 (실수로 빠지는 걸 막으려고) */}
              <div className="quantity">
                <button className="btn" type="button" aria-label={`${item.productName} 수량 줄이기`}
                        disabled={busy || item.quantity <= 1}
                        onClick={() => onChangeQuantity(item.cartItemId, item.quantity - 1)}>−</button>
                <output aria-label={`${item.productName} 수량`}>{item.quantity}</output>
                <button className="btn" type="button" aria-label={`${item.productName} 수량 늘리기`}
                        disabled={busy}
                        onClick={() => onChangeQuantity(item.cartItemId, item.quantity + 1)}>+</button>
              </div>
              <button type="button" className="text-button" disabled={busy} onClick={() => onRemove(item.cartItemId)}>
                삭제
              </button>
            </div>
          </article>
        ))}
      </section>

      <PriceSummary itemsAmount={cart.itemsAmount} feeRate={cart.feeRate} totalAmount={cart.totalAmount}>
        <button type="button" className="btn primary wide" disabled={busy || cart.items.length === 0} onClick={onNext}>
          주문하기
        </button>
      </PriceSummary>
    </div>
  )
}
