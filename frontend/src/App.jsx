import { useCallback, useEffect, useMemo, useState } from 'react';
import { useLocation } from 'react-router-dom';
import CheckoutPage from './c-order/pages/CheckoutPage.jsx';
import AdminOrdersPage from './c-order/pages/AdminOrdersPage.jsx';
import { addCartItem, getCart } from './c-order/api/cartApi.js';
import { AdminSidebar, ShopFooter, ShopHeader } from './components/Layout.jsx';
import { Page } from './components/Shared.jsx';
import { buildDepartures } from './data/adapters.js';
import { bakeries as sampleBakeries, departures as sampleDepartures, products as sampleProducts, readDemo, saveDemo, selectedRound, setBakeries } from './data/demo.js';
import { loadLiveData } from './data/live.js';
import { ManageMembers, ManageProducts, ManageRounds } from './pages/Admin.jsx';
import { Account, Guide, Profile } from './pages/Customer.jsx';
import { Catalog, Home, ProductDetail } from './pages/Storefront.jsx';
import AdminShippingContainer from './part-d/AdminShippingContainer';
import OrderLookupContainer from './part-d/OrderLookupContainer.jsx';
import { previewRounds } from './part-d/previewData.js';
import './compact.css';
import './styles/site.css';
import './c-order/partC.css';

const aliases = { '/admin': '/admin/products' };

// A파트 서버에 연결하지 못했을 때 보여줄 시안 데이터
const offlineData = { products: sampleProducts, bakeries: sampleBakeries, categories: [], rounds: [] };

export default function App() {
  // A파트 라이브 데이터. status: loading(불러오는 중) · ok(서버 데이터) · offline(서버 연결 실패, 시안 데이터)
  const [live, setLive] = useState({ status: 'loading', ...offlineData });
  const [cartCount, setCartCount] = useState(0);
  const [round, setRound] = useState(selectedRound);
  const [shipping, setShipping] = useState(() => readDemo('shipping', previewRounds));
  const [user, setUser] = useState(undefined); // [B] undefined=확인 중, null=비로그인
  const location = useLocation();
  const params = new URLSearchParams(location.search);
  const pathname = location.pathname.replace(/\/+$/, '') || '/';
  const path = pathname === '/' && params.get('view') === 'shipping' ? '/admin/shipping' : aliases[pathname] ?? pathname;

  // [B] 로그인한 회원 정보 불러오기
  useEffect(() => {
    fetch('/api/me')
      .then((res) => (res.ok ? res.json() : null))
      .then(setUser)
      .catch(() => setUser(null));
  }, []);

  // A파트: 서버에서 상품·빵집·카테고리·회차를 불러와요. 관리자 화면에서 등록·삭제한 뒤에도 reload로 다시 불러와요.
  const reload = useCallback(async () => {
    try {
      const data = await loadLiveData();
      setBakeries(data.bakeries);
      setLive({ status: 'ok', ...data });
    } catch {
      setBakeries(sampleBakeries);
      setLive({ status: 'offline', ...offlineData });
    }
  }, []);

  useEffect(() => {
    let cancelled = false;
    loadLiveData()
      .then((data) => {
        if (cancelled) return;
        setBakeries(data.bakeries);
        setLive({ status: 'ok', ...data });
      })
      .catch(() => {
        if (cancelled) return;
        setBakeries(sampleBakeries);
        setLive({ status: 'offline', ...offlineData });
      });
    return () => { cancelled = true; };
  }, []);

  const { products, bakeries, categories, rounds } = live;
  const categoryNames = useMemo(() => ['전체', ...new Set(products.map((product) => product.category))], [products]);
  const departures = useMemo(() => (live.status === 'ok' ? buildDepartures(rounds) : sampleDepartures), [live.status, rounds]);

  // C's server cart is the only cart used by checkout. A/B demo pages remain placeholders.
  useEffect(() => {
    if (path.startsWith('/admin/') || path === '/cart' || !user) return; // [B] 비로그인이면 장바구니 조회 안 함
    let active = true;
    getCart()
      .then(data => { if (active) setCartCount(data.items.reduce((sum, item) => sum + item.quantity, 0)); })
      .catch(() => { if (active) setCartCount(0); });
    return () => { active = false; };
  }, [path, user]);

  function chooseRound(next) {
    setRound(next);
    saveDemo('round', next);
  }

  async function addToCart(product, time, qty = 1) {
    const productId = Number(product.id);
    // Never translate mock IDs such as 'salt' into an unrelated database product.
    if (!Number.isSafeInteger(productId) || productId <= 0) {
      throw new Error('상품 정보는 시연용입니다. A파트 실제 상품 API 연동 후 장바구니에 담을 수 있어요.');
    }
    if (product.soldOut || qty < 1 || qty > product.limit) return false;
    // C's cart API does not accept a delivery round. It is selected at checkout.
    const data = await addCartItem(productId, qty);
    setCartCount(data.items.reduce((sum, item) => sum + item.quantity, 0));
    chooseRound(time);
    return true;
  }

  function updateShipping(id, status) {
    const next = shipping.map((entry) => entry.id === id ? { ...entry, status } : entry);
    setShipping(next);
    saveDemo('shipping', next);
  }

  if (live.status === 'loading') return <p className="loading-note" role="status">서버에서 데이터를 불러오는 중이에요…</p>;

  const offlineNotice = live.status === 'offline'
    ? <p className="offline-note" role="status">서버(localhost:8080)에 연결하지 못했어요. 시안용 샘플 데이터로 보여주고 있어요. 서버를 켠 뒤 새로고침해 주세요.</p>
    : null;

  let content;
  switch (path) {
    case '/': content = <Home products={products} addToCart={addToCart} round={round} chooseRound={chooseRound} bakeries={bakeries} categoryNames={categoryNames} departures={departures} />; break;
    case '/catalog': content = <Catalog products={products} params={params} bakeries={bakeries} categoryNames={categoryNames} departures={departures} />; break;
    case '/auth': content = <Account mode={params.get('mode')} />; break;
    case '/profile': content = <Profile user={user} />; break;
    case '/guide': content = <Guide />; break;
    case '/cart': content = <CheckoutPage setCartCount={setCartCount} />; break;
    case '/orders': content = (<OrderLookupContainer key={params.get('order') ?? ''} orderNumber={params.get('order') ?? ''}/>); break;
    case '/admin/products': content = <ManageProducts products={products} bakeries={bakeries} categories={categories} reload={reload} online={live.status === 'ok'} />; break;
    case '/admin/rounds': content = <ManageRounds products={products} bakeries={bakeries} rounds={rounds} reload={reload} online={live.status === 'ok'} />; break;
    case '/admin/orders': content = <AdminOrdersPage />; break;
    case '/admin/shipping': content = <AdminShippingContainer rounds={shipping} onChangeRoundStatus={updateShipping}/>; break;
    case '/admin/members': content = <ManageMembers />; break;
    default: {
      const item = path.startsWith('/products/') && products.find((product) => `/products/${product.id}` === path);
      content = item ? <ProductDetail item={item} products={products} round={round} chooseRound={chooseRound} addToCart={addToCart} departures={departures} /> : <Page title="페이지를 찾을 수 없어요" english=""><a className="btn primary" href="/">오빵도 홈으로</a></Page>;
    }
  }

  if (path.startsWith('/admin/')) {
    // [B] 관리자 화면은 관리자(role=ADMIN)만 볼 수 있어요. 데이터는 서버(LoginCheckFilter)가 한 번 더 막아요.
    if (user === undefined) return <p className="loading-note" role="status">로그인 정보를 확인하는 중이에요…</p>;
    if (user?.role !== 'ADMIN') {
      return <><ShopHeader path={path} user={user} cartCount={cartCount} rounds={rounds} />
        <Page title="관리자만 볼 수 있어요" english="ADMIN ONLY">
          <p>{user ? '관리자 계정으로 로그인해야 이 화면을 볼 수 있어요.' : '먼저 관리자 계정으로 로그인해 주세요.'}</p>
          <div className="button-row">{!user && <a className="btn primary" href="/auth">로그인</a>}<a className="btn" href="/">오빵도 홈으로</a></div>
        </Page><ShopFooter /></>;
    }
    return <div className="admin-layout"><AdminSidebar path={path} />{content}{offlineNotice}</div>;
  }

  return <>{offlineNotice}<ShopHeader path={path} user={user} cartCount={cartCount} rounds={rounds} />{content}<ShopFooter /></>;
}
