import { useEffect, useState } from 'react';
import { logout } from '../api/auth.js';
const shopLinks = [['전체 카테고리', '/catalog'], ['오늘의 출발 회차', '/#departures'], ['베스트', '/#best'], ['선물세트', '/catalog?type=선물세트'], ['케이크', '/catalog?type=케이크'], ['단체주문', '/catalog?type=단체주문'], ['제휴 빵집', '/#partners'], ['서울역 픽업', '/guide#pickup']];
export function Wordmark() {
  return <span className="wordmark"><span className="bread-bus" aria-hidden="true"><i /><i /><i /></span><span>오빵도</span></span>;
}

// [B] 헤더 카운트다운: 서버 회차 중 아직 마감 전인 모집중(OPEN) 회차의 마감 시각까지 남은 시간을 보여줘요.
const pad2 = (value) => String(value).padStart(2, '0');

function NextRoundTimer({ rounds }) {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(timer);
  }, []);

  const next = rounds
    .filter((row) => row.rawStatus === 'OPEN' && row.deadlineAt && new Date(row.deadlineAt).getTime() > now)
    .sort((a, b) => new Date(a.deadlineAt) - new Date(b.deadlineAt))[0];

  if (!next) {
    return <a className="shop-timer" href="/#departures"><strong>NOW</strong><span>지금 모집 중인 회차가 없어요</span><b>--:--:--</b></a>;
  }
  const left = Math.floor((new Date(next.deadlineAt).getTime() - now) / 1000);
  const text = `${pad2(Math.floor(left / 3600))}:${pad2(Math.floor((left % 3600) / 60))}:${pad2(left % 60)}`;
  const label = `${next.date} ${String(next.departureAt ?? '').slice(11, 16)} 회차 주문 마감까지`;
  return <a className="shop-timer" href="/#departures" aria-label={`${label} ${text}`}><strong>NOW</strong><span>{label}</span><b>{text}</b></a>;
}

export function ShopHeader({ path, cartCount, user, rounds = [] }) {
  const utility = [
    ...(user ? [] : [['로그인', '/auth'], ['회원가입', '/auth?mode=signup']]),
    ['주문조회', '/orders'], [`장바구니 (${cartCount})`, '/cart'], ['이용안내', '/guide'],
    ...(user?.role === 'ADMIN' ? [['관리자', '/admin/products']] : []),
  ];
  const current = path + window.location.search;
  return <header className="shop-header">
    <div className="shop-banner">학습용 프로젝트입니다 · 실제 주문·결제·배송은 이루어지지 않으며, 빵집은 모두 가상의 제휴처예요</div>
    <nav className="shop-utility" aria-label="고객 메뉴">{utility.map(([label, href]) => <a key={href} className={href.startsWith('/admin') ? 'admin-entry' : undefined} href={href} aria-current={current === href ? 'page' : undefined}>{label}</a>)}{user && <><span>{user.name}님</span><a href="/auth" onClick={(event) => { event.preventDefault(); logout(); }}>로그아웃</a></>}</nav>
    <div className="shop-masthead">
      <a className="brand-link" href="/" aria-label="오빵도 홈"><Wordmark /></a>
      <NextRoundTimer rounds={rounds} />
      <div className="shop-account"><a href="/profile"><i className="account-icon" aria-hidden="true" />회원정보</a><a href="/cart"><i className="basket-icon" aria-hidden="true" />장바구니</a></div>
    </div>
    <nav className="shop-categories" aria-label="상품 메뉴">{shopLinks.map(([label, href], index) => <a key={href} href={href} aria-current={current === encodeURI(href) ? 'page' : undefined}>{index === 0 && <i className="menu-icon" aria-hidden="true" />}{label}</a>)}</nav>
  </header>;
}

export function ShopFooter() {
  return <footer className="shop-footer">
    <div className="footer-columns">
      <div><a href="/" aria-label="오빵도 홈"><Wordmark /></a><p>대전 빵, 오늘 서울역에서.<br />KTX로 당일 서울역까지 배송하는 회차제 주문 서비스입니다.</p></div>
      <div><h2>고객센터</h2><p>전화 [자리] 0000-0000<br />운영시간 [확정 필요]<br />이메일 help@example.com</p></div>
      <div><h2>사업자 정보</h2><p>상호 오빵도 (학습용)<br />사업자등록번호 [자리]<br />통신판매업 신고 [자리]</p></div>
      <nav aria-label="바로가기"><h2>바로가기</h2><a href="/guide">이용안내</a><a href="/orders">주문조회</a><a href="/guide#pickup">서울역 픽업</a></nav>
    </div>
    <p className="footer-notice">학습용 프로젝트 · 모든 빵집·상품·가격은 가상이며 실제 판매·결제·배송이 이루어지지 않습니다.</p>
  </footer>;
}

const adminGroups = [
  ['상품·회차 (A)', [['상품·빵집 관리', '/admin/products'], ['회차 관리', '/admin/rounds']]],
  ['주문·결제 (C)', [['주문 관리', '/admin/orders']]],
  ['배송·픽업 (D)', [['배송·QR 처리', '/admin/shipping']]],
  ['회원 (B)', [['회원·포인트', '/admin/members']]],
];

export function AdminSidebar({ path }) {
  return <aside className="admin-sidebar">
    <div className="admin-brand"><Wordmark /><p>관리자 (학습용)</p></div>
    <nav aria-label="관리자 메뉴">{adminGroups.map(([title, links]) => <div key={title}><p>{title}</p>{links.map(([label, href]) => <a key={href} href={href} aria-current={path === href ? 'page' : undefined}>{label}</a>)}</div>)}</nav>
    <div className="sidebar-bottom"><a href="/">쇼핑몰 보기</a><a href="/auth" onClick={(event) => { event.preventDefault(); logout(); }}>로그아웃</a></div>
  </aside>;
}
