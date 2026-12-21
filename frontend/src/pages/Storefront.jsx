import { useEffect, useState } from 'react';
import { Art, Facts, Heading, Page } from '../components/Shared.jsx';
import { brandName, steps, won } from '../data/demo.js';

const slotStatus = (slot, round) => slot.state === 'confirmed' ? '마감 · 확정' : slot.state === 'failed' ? '마감 · 기준 미달' : slot.state === 'none' ? '회차 미개설' : round === slot.id ? '선택됨' : '모집중';
const slotNote = (slot) => slot.state === 'confirmed' ? '기준 달성 · 배송 확정' : slot.state === 'failed' ? '기준 미달 · 주문 취소' : slot.state === 'none' ? '오늘 개설된 회차가 없어요' : '확정 기준 달성률';

const slides = [
  ['갓 구운 대전 빵,', '오늘 서울역에서.', '제휴 빵집이 직접 굽고 KTX가 실어 나르는 당일 배송. 서울역에서 픽업하세요.', '오늘 출발 회차 보기', '#departures', '대표 상품 사진 · 시그니처 소금빵', 'gold'],
  ['하루 세 번', '대전에서 출발해요.', '11:00 · 14:00 · 17:00 중 서울역에서 받기 편한 회차를 골라보세요.', '회차 고르기', '#departures', '대전 출발 회차', 'cream'],
  ['빵집 직판', '정식 제품을 만나요.', '가온당 베이커리, 밀밭집, 보리와 바다제과의 빵을 한곳에서 만나보세요.', '제휴 빵집 보기', '#partners', '제휴 빵집 사진', 'peach'],
];

function Hero() {
  const [active, setActive] = useState(0);
  const [playing, setPlaying] = useState(false);
  useEffect(() => {
    if (!playing) return;
    const timer = setInterval(() => setActive((index) => (index + 1) % slides.length), 6500);
    return () => clearInterval(timer);
  }, [playing]);
  const [first, second, body, action, href, label, tone] = slides[active];
  return <>
    <section className="hero-band" aria-label="오빵도 소개">
      <div className="shop-width hero-grid">
        <div><p className="hero-kicker">DAEJEON → SEOUL · SAME DAY</p><h1>{first}<br />{second}</h1><p className="hero-copy">{body}</p><a className="btn primary" href={href}>{action} <span aria-hidden="true">→</span></a></div>
        <Art tone={tone} badge={active === 0 ? 'BEST' : undefined} label={label} className="hero-art" />
      </div>
    </section>
    <div className="shop-width slide-row">
      <div className="slide-options">{['갓 구운 대전 빵, 오늘 서울역에서', '하루 세 번 출발해요', '빵집 직판 정식 제품'].map((title, index) => <button key={title} type="button" aria-pressed={index === active} onClick={() => setActive(index)}><b>0{index + 1}</b> {title}</button>)}</div>
      <div className="button-row slide-controls"><button className="btn" aria-label={playing ? '자동 재생 정지' : '자동 재생'} type="button" onClick={() => setPlaying(!playing)}>{playing ? 'Ⅱ' : '▶'}</button><button className="btn" type="button" aria-label="이전 소개" onClick={() => setActive((active + slides.length - 1) % slides.length)}>‹</button><button className="btn" aria-label="다음 소개" type="button" onClick={() => setActive((active + 1) % slides.length)}>›</button></div>
    </div>
  </>;
}

export function ProductCard({ item, rank, onAdd, simple = false }) {
  return <article className={`product-card ${simple ? 'product-flat' : ''}`}>
    <a className="product-link" href={`/products/${item.id}`}>
      <Art tone={simple ? item.tone : 'cream'} badge={rank ?? item.badge} />
      <div className="product-copy"><p>{brandName(item.bakery)}{!simple && <em> · 가상 제휴처</em>}</p><h3>{item.name}</h3><strong>{won(item.price)}</strong><small>회차당 최대 {item.limit}개{!simple && ` · 누적 ${item.sold}개`}</small></div>
    </a>
    {onAdd && <button className="btn wide" type="button" disabled={item.soldOut} onClick={() => onAdd(item)}>{item.soldOut ? '품절' : '장바구니 담기'}</button>}
  </article>;
}

export function HowTo() {
  return <div className="how-grid">{steps.map(([title, body], index) => <article key={title}><b>0{index + 1}</b><h3>{title}</h3><p>{body}</p></article>)}</div>;
}

export function Home({ products, addToCart, round, chooseRound, bakeries, categoryNames, departures }) {
  const [filter, setFilter] = useState('전체');
  const [notice, setNotice] = useState('');
  const shown = products.filter((product) => filter === '전체' || product.category === filter);
  const currentRound = departures.find((slot) => slot.id === round) ?? departures[1];

  async function addProduct(product) {
    try {
      const added = await addToCart(product, round);
      setNotice(added ? `${product.name}을 장바구니에 담았어요.` : '이 회차의 구매 가능 수량을 확인해 주세요.');
    } catch (error) {
      setNotice(error.response?.data?.message ?? error.userMessage ?? error.message ?? '장바구니 담기에 실패했습니다.');
    }
  }

  return <main className="shop-home">
    <Hero />
    <div className="shop-width home-content">
      <section className="home-section" id="departures"><Heading title="오늘의 출발 회차" english="DEPARTURE ROUNDS" note="기준 수량을 채우면 배송이 확정돼요" level="h2" />
        <div className="departure-grid">{departures.map((slot, index) => <button type="button" className="departure-card" disabled={slot.closed} aria-pressed={round === slot.id} key={slot.id} onClick={() => chooseRound(slot.id)}>
          <span className="spread"><b>{index + 1}회차</b><em>{slotStatus(slot, round)}</em></span><span className="departure-time"><strong>{slot.id}</strong> 대전 출발</span>
          <span className="spread"><span>{slotNote(slot)}</span><b>{slot.percent}%</b></span><progress max="100" value={slot.percent} aria-label={`${slot.id} 회차 달성률`} />
        </button>)}</div>
        <div className="round-banner"><span>선택한 회차 <b>{round}</b> · 마감 {currentRound.cutoff} (시연용)</span><a href="#best" className="btn gold">이 회차로 빵 담으러 가기 →</a></div>
      </section>
      <section className="home-section" id="best"><Heading title="베스트 상품" english="BEST" note={`${shown.length}개 상품`} level="h2" />
        <div className="filter-tabs" aria-label="상품 종류">{categoryNames.map((label) => <button type="button" key={label} aria-pressed={label === filter} onClick={() => { setFilter(label); setNotice(''); }}>{label}</button>)}</div>
        <p className="action-notice" role="status">{notice}</p>
        <div className="product-grid home-products">{shown.map((item, index) => <ProductCard key={item.id} item={item} rank={filter === '전체' && index < 4 ? index + 1 : null} onAdd={addProduct} simple />)}</div>
      </section>
      <div className="promo-grid home-section">
        <article><p>FOR GIFT</p><h2>생일·집들이 선물은<br />지역 명물 케이크로</h2><p>선물 세트를 서울역에서 바로 받아가요.</p><a href="/catalog?type=선물세트">선물세트 보기 +</a></article>
        <article><p>FOR TEAM</p><h2>회사·모임 간식은<br />한 번에, 수수료는 낮게</h2><p>대량 주문하면 오빵도 수수료율이 내려가요.</p><a href="/catalog?type=단체주문">단체주문 보기 +</a></article>
      </div>
      <section className="home-section" id="partners"><Heading level="h2" title="제휴 빵집" english="PARTNERS" note="빵집이 직접 판매하고 오빵도는 주문 중개와 운반을 맡아요" />
        <div className="partner-grid">{bakeries.map((shop) => <a className="partner-card" href={`/catalog?bakery=${shop.id}`} key={shop.id}><Art label="매장 사진" tone={shop.tone} /><div><h3>{shop.name}</h3><p>{shop.description}</p><small>대표 · {shop.signature}</small></div></a>)}</div>
      </section>
      <section className="home-section"><Heading level="h2" title="이용 방법" english="HOW IT WORKS" note={<a href="/guide">이용안내 자세히 보기 +</a>} /><HowTo /></section>
    </div>
    <section className="pickup-band"><div className="shop-width pickup-inner"><div><p className="hero-kicker">SEOUL STATION PICK-UP</p><h2>서울역에서 주문번호<br />QR만 보여주세요</h2><Facts rows={[["장소", '서울역 [픽업 장소 확정 필요]'], ['수령 방법', '픽업 대기 알림 후 주문조회에서 QR 확인'], ['미수령 시', '미수령 처리 규칙은 이용안내 참고']]} /><a href="/guide#pickup">서울역 픽업 안내 →</a></div><Art className="map-art" label="지도 자리"><b className="map-pin">오빵도 픽업존</b></Art></div></section>
  </main>;
}

export function Catalog({ products, params, bakeries, categoryNames, departures = [] }) {
  const [type, setType] = useState(() => categoryNames.includes(params.get('type')) ? params.get('type') : '전체');
  const [bakery, setBakery] = useState(params.get('bakery') ?? '');
  const [sort, setSort] = useState('인기순');
  const visible = products.filter((item) => (type === '전체' || type === item.category) && (!bakery || bakery === String(item.bakery)));
  visible.sort((a, b) => sort === '낮은 가격순' ? a.price - b.price : sort === '높은 가격순' ? b.price - a.price : b.sold - a.sold);

  return <Page title="전체 카테고리" english="ALL CATEGORIES" note={`가상 제휴처 ${bakeries.length}곳 · 상품 ${products.length}종 (시연용)`}>
    <div className="catalog-layout">
      <aside className="catalog-filters" aria-label="상품 필터">
        <h2>종류</h2>{categoryNames.map((name) => <button type="button" key={name} aria-pressed={type === name} onClick={() => setType(name)}>{name}<small>{products.filter((item) => name === '전체' || item.category === name).length}</small></button>)}
        <h2>빵집</h2>{[{ id: '', name: '전체 빵집' }, ...bakeries].map((shop) => <button type="button" key={shop.name} aria-pressed={bakery === String(shop.id)} onClick={() => setBakery(String(shop.id))}><i />{shop.name}</button>)}
        <div className="catalog-note"><b>오늘의 출발 회차</b><span>{(() => { const open = departures.find((slot) => slot.state === 'open'); return open ? `${open.id} 회차 모집중` : '오늘 모집 중인 회차가 없어요'; })()}</span><a href="/#departures">회차 확인하기</a></div>
      </aside>
      <section aria-label="상품 목록"><div className="catalog-toolbar spread"><p>총 <strong>{visible.length}</strong>개 상품</p><div className="filter-tabs">{['인기순', '낮은 가격순', '높은 가격순'].map((label) => <button type="button" key={label} aria-pressed={label === sort} onClick={() => setSort(label)}>{label}</button>)}</div></div>
        {visible.length ? <div className="product-grid">{visible.map((item) => <ProductCard key={item.id} item={item} />)}</div> : <p className="empty-panel">선택한 조건의 상품이 없습니다.</p>}
      </section>
    </div>
  </Page>;
}

export function Quantity({ value, max, onChange, label }) {
  return <div className="quantity"><button className="btn" type="button" disabled={value <= 1} onClick={() => onChange(value - 1)} aria-label={`${label} 수량 줄이기`}>−</button><output aria-label={`${label} 수량`}>{value}</output><button className="btn" type="button" disabled={value >= max} onClick={() => onChange(value + 1)} aria-label={`${label} 수량 늘리기`}>+</button></div>;
}

export function ProductDetail({ item, products, round, chooseRound, addToCart, departures }) {
  const [quantity, setQuantity] = useState(Math.min(4, item.limit));
  const [notice, setNotice] = useState('');
  const related = products.filter((product) => product.bakery === item.bakery && product.id !== item.id);

  async function add(direct = false) {
    try {
      if (!await addToCart(item, round, quantity)) {
        setNotice('이 회차의 구매 가능 수량을 확인해 주세요.');
        return;
      }
      if (direct) window.location.assign('/cart?step=order');
      else setNotice('장바구니에 담았어요.');
    } catch (error) {
      setNotice(error.response?.data?.message ?? error.userMessage ?? error.message ?? '장바구니 담기에 실패했습니다.');
    }
  }

  return <main className="shop-width shop-page">
    <div className="crumb"><a href="/">홈</a> › <a href="/catalog">전체 카테고리</a> › <strong>상품 상세</strong></div>
    <div className="detail-grid">
      <Art tone="cream" badge={item.badge === 'BEST' ? 'BEST 1위' : item.badge} />
      <section aria-label="상품 정보"><p className="muted">{brandName(item.bakery)} <em>· 가상 제휴처 · 대전</em></p><h1 className="display-title">{item.name}</h1><p className="detail-price">{won(item.price)}</p>
        <Facts rows={[["수령", '서울역 QR 픽업'], ['수량 제한', `회차당 최대 ${item.limit}개`], ['배송비', '빵값의 12% (시연용)']]} />
        <div className="round-options">{departures.map((slot) => <button key={slot.id} type="button" disabled={slot.closed} aria-pressed={round === slot.id} onClick={() => chooseRound(slot.id)}><b>{slot.id}</b><span>{slot.state === 'none' ? '미개설' : slot.closed ? '마감' : `${slot.percent}% 모집`}</span></button>)}</div>
        <div className="quantity-box spread"><strong>수량</strong><Quantity value={quantity} max={item.limit} onChange={setQuantity} label={item.name} /></div>
        <div className="detail-total spread"><b>빵값 합계</b><strong>{won(item.price * quantity)}</strong></div>
        <div className="two-actions"><button type="button" className="btn" disabled={item.soldOut} onClick={() => add()}>{item.soldOut ? '품절' : '장바구니 담기'}</button><button type="button" className="btn primary" disabled={item.soldOut} onClick={() => add(true)}>바로 주문</button></div>
        <p className="action-notice" role="status">{notice}{notice === '장바구니에 담았어요.' && <> · <a href="/cart">장바구니 보기</a></>}</p>
        <p className="muted">학습용 프로젝트 · 실제 결제·배송은 이루어지지 않아요.</p>
      </section>
    </div>
    {related.length > 0 && <section className="home-section"><Heading level="h2" title="이 빵집의 다른 빵" english="MORE FROM THIS BAKERY" /><div className="product-grid related-grid">{related.map((product) => <ProductCard key={product.id} item={product} />)}</div></section>}
  </main>;
}
