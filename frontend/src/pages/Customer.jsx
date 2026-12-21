import { useEffect, useState } from 'react';
import { logout } from '../api/auth.js';
import { Art, Badge, Facts, Fields, Heading, Page } from '../components/Shared.jsx';
import { brandName, readDemo, saveDemo, won } from '../data/demo.js';
import { NORMAL_STEPS, STATUS_LABELS } from '../part-d/previewData.js';
import { HowTo, Quantity } from './Storefront.jsx';
import { getMyOrders } from '../api/orderApi.js';

export function Account({ mode }) {
  const signup = mode === 'signup';
  async function submit(event) {
    event.preventDefault();
    const body = Object.fromEntries(new FormData(event.target));
    if (signup) body.termsAgreed = true;
    const res = await fetch(signup ? '/api/signup' : '/api/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
    });
    if (res.ok) {
      window.location.assign(signup ? '/auth' : '/profile');
    } else {
      const err = await res.json().catch(() => null);
      window.alert(err?.message ?? '요청에 실패했어요');
    }
  }
  return <main className="shop-width shop-page">
    <div className="crumb"><a href="/">홈</a> › <strong>로그인 · 회원가입</strong></div>
    <div className="auth-box"><h1 className="sr-only">{signup ? '회원가입' : '로그인'}</h1>
      <nav className="auth-tabs" aria-label="로그인 및 회원가입"><a href="/auth" aria-current={!signup ? 'page' : undefined}>로그인</a><a href="/auth?mode=signup" aria-current={signup ? 'page' : undefined}>회원가입</a></nav>
      <form onSubmit={submit} className="stack">
        {signup && <Fields label="이름"><input name="name" placeholder="시연용 이름" required autoComplete="off" /></Fields>}
        {signup && <Fields label="휴대폰 번호"><input name="phone" placeholder="010-0000-0000" required autoComplete="off" /></Fields>}
        <Fields label="이메일"><input name="email" placeholder="you@example.com" type="email" autoComplete="off" required /></Fields>
        <Fields label="비밀번호"><input name="password" type="password" minLength="8" placeholder="8자 이상" autoComplete={signup ? 'new-password' : 'current-password'} required /></Fields>
        <button className="btn primary wide" type="submit">{signup ? '회원가입' : '로그인'}</button>
      </form>
      <p className="auth-hint">시연용 양식입니다. 예시 이메일과 비밀번호로 진행할 수 있어요.<br /><a href="/admin/products">관리자 페이지 열기 →</a></p>
    </div>
  </main>;
}

export function Profile({ user }) {
  useEffect(() => {
    if (user === null) window.location.replace('/auth');
  }, [user]);
  if (!user) return <Page title="회원정보" english="MY PAGE" note="불러오는 중" />;
  return <ProfileBody user={user} />;
}

function ProfileBody({ user }) {
  const [editing, setEditing] = useState(false);
  const [phone, setPhone] = useState(user.phone);
  const [alert, setAlert] = useState(user.notifyEnabled);
  // [B] 최근 주문: 내 주문 목록(GET /api/orders)의 첫 번째 주문. undefined=불러오는 중, null=주문 없음
  const [recent, setRecent] = useState(undefined);

  useEffect(() => {
    getMyOrders()
      .then((list) => setRecent(list[0] ?? null))
      .catch(() => setRecent(null));
  }, []);

  async function save(nextPhone, nextAlert) {
  const res = await fetch('/api/me', {
    method: 'PATCH',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ phone: nextPhone, notifyEnabled: nextAlert }),
  });
  if (!res.ok) {
    const err = await res.json().catch(() => null);
    window.alert(err?.message ?? '저장에 실패했어요');
    return false;
  }
  return true;
}

  return <Page title="회원정보" english="MY PAGE" note="테스트 계정">
    <div className="two-columns">
      <section><h2 className="sub-head">기본 정보</h2>
        <div className="profile-intro"><span className="profile-avatar" aria-hidden="true">빵</span><div><h3>{user.name}님</h3><p className="muted">{user.email}</p></div></div>
        <form onSubmit={async (event) => { event.preventDefault();
  if (editing && !(await save(phone, alert))) return;
  setEditing(!editing); }}><Fields label="휴대폰 번호"><div className="phone-form"><input type="tel" value={phone} onChange={(event) => setPhone(event.target.value)} readOnly={!editing} required /><button className="btn" type="submit">{editing ? '저장' : '수정'}</button></div></Fields></form>
        <div className="profile-notice spread"><div><b>픽업 알림</b><p className="muted">서울역 도착 시 알려드려요</p></div><button className="toggle" type="button" role="switch" aria-label="픽업 알림" aria-checked={alert} onClick={async () => { if (await save(phone, !alert)) setAlert(!alert); }} /></div>
        <a className="btn wide" href="/auth" onClick={(event) => { event.preventDefault(); logout(); }}>로그아웃</a>
      </section>
      <section><h2 className="sub-head">최근 주문</h2>{recent === undefined ? <p className="muted">주문을 불러오는 중이에요…</p> : recent ? <a className="profile-order spread" href={`/orders?order=${encodeURIComponent(recent.orderNo)}`}><div><b>{recent.orderNo}</b><p>{recent.createdAt?.slice(0, 10)}</p></div><div><Badge tone="rust">{STATUS_LABELS[recent.status] ?? recent.statusDescription}</Badge><p><b>{won(recent.payAmount)}</b></p></div></a> : <p className="muted">아직 주문이 없어요.</p>}<a className="btn primary wide" href="/orders">전체 주문 보기</a>
        <article className="pane profile-points"><div className="spread"><h3>내 포인트</h3><strong className="large-value">{user.pointBalance} P</strong></div><Facts rows={[['적립 내역', '준비 중이에요']]} /><p className="muted">결제금액의 5% 적립 (시연용) · 사용은 추후 제공 예정이에요.</p></article>
        <div className="catalog-note"><b>학습용 프로젝트</b><span>실제 주문·결제는 이루어지지 않아요.</span></div>
      </section>
    </div>
  </Page>;
}

const rules = [
  ['운영 회차', '하루 3회 · 대전 출발 11:00 / 14:00 / 17:00'], ['주문 마감', '출발 30분 전 (11:00 회차는 10:30)'],
  ['확정 기준', '상품별 최대 수량을 채우거나 마감 시각에 회차 합계가 기준 수량 이상이면 확정돼요.'], ['기준 미달 시', '주문이 취소되고 전액 환불돼요.'],
  ['주문 취소', '고객은 마감 전, 관리자는 서울 출발 전까지 취소할 수 있어요.'], ['결제대기 주문', '대전 출발 30분 전에 자동 만료돼요.'],
  ['배송 수수료', '시연용: 빵값의 12% · 5만원 이상 9% · 10만원 이상 6%'], ['포인트', '결제금액의 5%가 적립돼요. 포인트 사용은 추후 제공 예정이에요.'],
];
const faq = [
  ['실제로 결제되나요?', '테스트 화면이라 실제 결제는 이루어지지 않아요.'], ['빵집은 실제로 있나요?', '시안에 표시된 빵집은 모두 가상의 제휴처예요.'],
  ['회차가 확정되지 않으면 어떻게 되나요?', '기준 수량 미달 시 시연 규칙에 따라 주문이 취소되고 전액 환불돼요.'],
  ['픽업은 어디에서 하나요?', '서울역 픽업 존에서 수령하는 설정이에요. 세부 장소는 확정 후 안내합니다.'],
  ['수령하지 않으면요?', '시안에서는 서울역 도착 후 2일 안에 수령하지 않으면 주문이 만료되는 것으로 안내해요.'],
];

export function Guide() {
  return <Page title="이용안내" english="GUIDE" note="처음이라면 위에서부터 읽어보세요">
    <HowTo />
    <section className="home-section" id="pickup"><Heading level="h2" title="서울역 픽업" english="SEOUL STATION PICKUP" note="수령 장소와 시간은 확정되면 갱신돼요" />
      <div className="two-columns"><Art className="map-art guide-map" label="지도 자리"><b className="map-pin">서울역 픽업 존 [확정 필요]</b></Art><Facts rows={[["수령 방법", <><a href="/orders">주문조회</a>에서 QR을 열어 직원에게 보여주세요.</>], ['수령 시간', '서울역 도착 후 수령 가능 (회차별 시간 확정 필요)'], ['미수령 시', '서울역 도착 후 2일 안에 받지 않으면 시연 규칙상 주문이 만료돼요.'], ['문의', '고객센터 [자리]']]} /></div>
    </section>
    <section className="home-section"><Heading level="h2" title="주문 상태 6단계" english="ORDER STATUS" /><ol className="guide-steps">{NORMAL_STEPS.map((key, index) => <li key={key}><span>STEP {index + 1}</span><strong>{STATUS_LABELS[key]}</strong></li>)}</ol></section>
    <section className="home-section"><Heading level="h2" title="회차 · 수수료 · 환불" english="RULES" /><dl className="guide-rules">{rules.map(([name, copy]) => <div key={name}><dt>{name}</dt><dd>{copy}</dd></div>)}</dl></section>
    <section className="home-section"><Heading level="h2" title="자주 묻는 질문" english="FAQ" />{faq.map(([question, answer]) => <details className="faq" key={question}><summary>{question}</summary><p>{answer}</p></details>)}</section>
  </Page>;
}

const checkoutLabels = ['장바구니', '주문서·결제', '주문완료'];

export function Cart({ products, cart, updateCart, checkout }) {
  const [step, setStep] = useState(checkout && cart.length ? 1 : 0);
  const [done, setDone] = useState(null);
  const lines = cart.flatMap((line) => {
    const item = products.find((product) => product.id === line.id);
    return item ? [{ ...line, item }] : [];
  });
  const subtotal = lines.reduce((sum, { item, qty }) => sum + item.price * qty, 0);
  const rate = subtotal >= 100000 ? 6 : subtotal >= 50000 ? 9 : 12;
  const fee = Math.round(subtotal * rate / 1000) * 10;
  const total = subtotal + fee;
  const points = Math.floor(total / 100);

  function pay(event) {
    event.preventDefault();
    if (!lines.length) return;
    const previous = readDemo('orders', []);
    const orderNumber = `OB-D${String(previous.length + 1).padStart(4, '0')}`;
    const detail = { orderNumber, date: '오늘', productName: `${lines[0].item.name}${lines.length > 1 ? ` 외 ${lines.length - 1}건` : ''}`, totalPrice: total, status: 'RECEIVED', roundLabel: Array.from(new Set(lines.map((line) => line.round))).join(' · ') + ' 회차', items: lines.map((line) => ({ productName: line.item.name, bakeryName: brandName(line.item.bakery), quantity: line.qty })) };
    saveDemo('orders', [detail, ...previous]);
    setDone({ orderNumber, total });
    updateCart([]);
    setStep(2);
  }

  return <Page title="장바구니 · 주문서 · 결제" english="CART & CHECKOUT" note="테스트 결제 · 실제 청구 없음">
    <ol className="checkout-steps">{checkoutLabels.map((label, index) => <li key={label} aria-current={index === step ? 'step' : undefined}><b>{index + 1}</b>{label}</li>)}</ol>
    {step === 2 ? <section className="pane order-done"><h2>주문이 완료됐어요</h2><p>{done.orderNumber} · {won(done.total)} (시연용)</p><a className="btn primary" href={`/orders?order=${done.orderNumber}`}>주문조회 보기</a></section> : <div className="two-columns cart-columns">
      {step === 0 ? <section className="cart-list" aria-label="장바구니 상품">{lines.length ? lines.map(({ key, item, qty, round }) => <article className="cart-item" key={key}><Art tone="cream" label="상품 사진" /><div><p className="muted">{brandName(item.bakery)} · {round}</p><h2><a href={`/products/${item.id}`}>{item.name}</a></h2><b>{won(item.price)}</b></div><div><Quantity value={qty} max={item.limit} label={item.name} onChange={(next) => updateCart(cart.map((line) => line.key === key ? { ...line, qty: next } : line))} /><button type="button" className="text-button" onClick={() => updateCart(cart.filter((line) => line.key !== key))}>삭제</button></div></article>) : <div className="empty-panel">장바구니가 비었어요. <a href="/catalog">상품 보러 가기 →</a></div>}</section>
        : <form id="checkout-form" className="pane stack" onSubmit={pay}><h2>주문자 정보</h2><Fields label="받는 분"><input required defaultValue="빵순례자" /></Fields><Fields label="연락처"><input type="tel" required defaultValue="010-0000-0000" /></Fields><Fields label="수령 장소"><input readOnly value="서울역 픽업" /></Fields><label className="check-row"><input type="checkbox" required /> 테스트 주문임을 확인했습니다.</label><button className="text-button" type="button" onClick={() => setStep(0)}>장바구니로 돌아가기</button></form>}
      <aside className="cart-summary"><h2>결제 금액</h2><Facts rows={[["빵값", won(subtotal)], [`배송 수수료 (${rate}%)`, won(fee)]]} /><div className="spread checkout-total"><b>총 결제금액</b><strong>{won(total)}</strong></div><p className="muted">5만원 이상 9%, 10만원 이상 6% 수수료 (시연용)</p><div className="spread checkout-points"><span>적립 예정 포인트</span><b>{points} P</b></div>
        {step === 0 ? <button type="button" className="btn primary wide" disabled={!lines.length} onClick={() => setStep(1)}>주문하기</button> : <button type="submit" form="checkout-form" className="btn primary wide">테스트 결제하기</button>}
      </aside>
    </div>}
  </Page>;
}
