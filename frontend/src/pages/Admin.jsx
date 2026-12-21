import { Fragment, useEffect, useState } from 'react';
import { Badge, Facts, Fields, Heading, Table } from '../components/Shared.jsx';
import { api } from '../api.js';
import { SLOTS, addMinutes, timeOf, todayString } from '../data/adapters.js';
import { adminOrders, brandName, readDemo, saveDemo, won } from '../data/demo.js';
import { fetchMembers, fetchPointHistory, adjustPoints } from '../api/admin.js'; // [B] 회원 관리 실데이터

function AdminPage({ title, english, note, children }) {
  return <main className="admin-page"><Heading title={title} english={english} note={note} />{children}</main>;
}

export function ManageProducts({ products, bakeries, categories, reload, online }) {
  const [picked, setPicked] = useState(null);
  const [message, setMessage] = useState('');
  const [editing, setEditing] = useState(null); // 수정 중인 상품 (없으면 null = 새 상품 등록)
  const [bakeryMode, setBakeryMode] = useState(null); // 'new' 빵집 등록 · 'edit' 빵집 수정 · null 닫힘
  const active = bakeries.find((shop) => shop.id === picked) ?? bakeries[0];
  const shown = active ? products.filter((item) => item.bakery === active.id) : [];

  async function register(event) {
    event.preventDefault();
    const formElement = event.currentTarget;
    const form = new FormData(formElement);
    const name = form.get('name').trim();
    if (!name || !active) return;
    const categoryId = Number(form.get('category')) || categories[0]?.id;
    if (!editing && !categoryId) { setMessage('먼저 카테고리를 하나 만들어 주세요.'); return; }
    const image = form.get('image').trim() || null;
    try {
      if (editing) {
        // 수정: 서버의 PUT /api/products/{id} (이름·가격·설명·이미지만 바뀌어요)
        await api.updateProduct(editing.id, { name, price: Number(form.get('price')), description: editing.description || null, imageUrl: image });
        setEditing(null);
        setMessage(`${name} 수정 완료`);
      } else {
        await api.createProduct({ bakery: { id: active.id }, category: { id: categoryId }, name, price: Number(form.get('price')), description: null, imageUrl: image });
        formElement.reset();
        setMessage(`${name} 등록 완료`);
      }
      await reload();
    } catch {
      setMessage('저장하지 못했어요. 서버와 입력값을 확인해 주세요.');
    }
  }

  async function saveBakery(event) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    // 서버(Bakery 엔티티)는 이름·대표자·지역·시리얼번호가 비어 있으면 저장하지 않아요
    const body = {
      serialNo: form.get('serial').trim(),
      name: form.get('name').trim(),
      ownerName: form.get('owner').trim(),
      region: form.get('region').trim(),
      description: form.get('description').trim() || null,
      imageUrl: form.get('image').trim() || null,
    };
    if (!body.name) return;
    try {
      if (bakeryMode === 'edit') await api.updateBakery(active.id, body);
      else await api.createBakery(body);
      setMessage(`빵집 ${body.name} ${bakeryMode === 'edit' ? '수정' : '등록'} 완료`);
      setBakeryMode(null);
      await reload();
    } catch {
      setMessage('빵집을 저장하지 못했어요. 시리얼번호가 겹치지 않는지 확인해 주세요.');
    }
  }

  async function removeBakery() {
    if (!window.confirm(`'${active.name}' 빵집을 삭제할까요?`)) return;
    try {
      await api.deleteBakery(active.id);
      setPicked(null);
      setMessage(`빵집 ${active.name}을 삭제했어요.`);
      await reload();
    } catch {
      setMessage('빵집을 삭제할 수 없어요. 상품이나 회차가 남아 있을 수 있어요.');
    }
  }

  // 카테고리 추가·삭제 (서버 POST·DELETE /api/categories)
  async function addCategory(event) {
    event.preventDefault();
    const formElement = event.currentTarget;
    const name = new FormData(formElement).get('categoryName').trim();
    if (!name) return;
    try {
      await api.createCategory(name);
      formElement.reset();
      setMessage(`카테고리 ${name} 추가 완료`);
      await reload();
    } catch {
      setMessage('카테고리를 추가하지 못했어요. 서버를 확인해 주세요.');
    }
  }

  async function removeCategory(category) {
    if (!window.confirm(`'${category.name}' 카테고리를 삭제할까요?`)) return;
    try {
      await api.deleteCategory(category.id);
      setMessage(`카테고리 ${category.name}을 삭제했어요.`);
      await reload();
    } catch {
      setMessage('카테고리를 삭제할 수 없어요. 이 카테고리를 쓰는 상품이 있을 수 있어요.');
    }
  }

  const categoryPane = <form onSubmit={addCategory} className="pane admin-form stack"><h3>카테고리</h3>
    {categories.length ? <ul className="category-list">{categories.map((category) => <li key={category.id} className="spread"><span>{category.name}</span><button type="button" className="btn small danger" disabled={!online} onClick={() => removeCategory(category)}>삭제</button></li>)}</ul> : <p className="muted">카테고리가 없어요. 상품을 등록하려면 먼저 하나 만들어 주세요.</p>}
    <Fields label="새 카테고리 이름"><input name="categoryName" placeholder="예) 소금빵" required /></Fields>
    <div className="button-row"><button className="btn small" type="submit" disabled={!online}>+ 카테고리 추가</button></div></form>;

  async function toggleSoldOut(item) {
    try {
      await api.setSoldOut(item.id, !item.soldOut);
      await reload();
    } catch {
      setMessage('품절 상태를 바꾸지 못했어요. 서버를 확인해 주세요.');
    }
  }

  async function remove(item) {
    if (!window.confirm(`'${item.name}' 상품을 삭제할까요?`)) return;
    try {
      await api.deleteProduct(item.id);
      setMessage(`${item.name} 상품을 삭제했어요.`);
      await reload();
    } catch {
      setMessage('삭제할 수 없어요. 이미 회차에서 쓰는 상품일 수 있어요.');
    }
  }

  const bakeryForm = (base) => <form key={bakeryMode + (base?.id ?? 'new')} onSubmit={saveBakery} className="pane admin-form stack"><h3>{base ? '빵집 수정' : '새 빵집 등록'}</h3>
    <Fields label="빵집 이름"><input name="name" defaultValue={base?.name} required /></Fields>
    <Fields label="대표자"><input name="owner" defaultValue={base?.owner} required /></Fields>
    <Fields label="지역"><input name="region" defaultValue={base?.region} placeholder="예) 대전" required /></Fields>
    <Fields label="시리얼번호 (중복 불가, 등록 후 수정 불가)"><input name="serial" defaultValue={base?.serial} readOnly={Boolean(base)} required /></Fields>
    <Fields label="소개"><input name="description" defaultValue={base?.description} /></Fields>
    <Fields label="이미지 URL"><input name="image" type="url" defaultValue={base?.image} placeholder="https://..." /></Fields>
    <div className="button-row"><button className="btn primary small" type="submit" disabled={!online}>저장</button><button className="btn small" type="button" onClick={() => setBakeryMode(null)}>취소</button></div></form>;

  if (!active) return <AdminPage title="상품·빵집 관리" english="PRODUCTS" note="등록된 빵집이 없어요"><p className="action-notice" role="status">{online ? '서버에 등록된 빵집이 없어요. 아래에서 첫 빵집을 등록해 주세요.' : '서버에 연결하지 못했어요. 서버를 켠 뒤 새로고침해 주세요.'}</p>{online && bakeryForm(null)}</AdminPage>;

  return <AdminPage title="상품·빵집 관리" english="PRODUCTS" note="빵집을 고르면 그 빵집의 상품이 보여요">
    {!online && <p className="offline-note" role="status">서버에 연결하지 못했어요. 샘플 데이터라서 등록·삭제는 동작하지 않아요.</p>}
    <div className="admin-products-grid"><aside className="bakery-list"><h2>빵집</h2>{bakeries.map((shop) => <button key={shop.id} type="button" aria-pressed={shop.id === active.id} onClick={() => { setPicked(shop.id); setMessage(''); }}><b>{shop.name}</b><small>상품 {products.filter((item) => item.bakery === shop.id).length}개</small></button>)}
      <div className="button-row"><button type="button" className="btn small" disabled={!online} onClick={() => setBakeryMode('new')}>+ 빵집 등록</button></div>
      {bakeryMode ? bakeryForm(bakeryMode === 'edit' ? active : null) : <div className="pane"><h3>{active.name}</h3><p>가상 제휴처 · 대표자 {active.owner || '—'}</p><p>시리얼번호 {active.serial || '—'}</p><small>시리얼번호는 지점 구분용이에요.</small><div className="button-row"><button type="button" className="btn small" disabled={!online} onClick={() => setBakeryMode('edit')}>수정</button><button type="button" className="btn small danger" disabled={!online} onClick={removeBakery}>삭제</button></div></div>}
      {categoryPane}
    </aside><section aria-label="선택한 빵집 상품">
      <Table caption="빵집 상품" headers={['상품명', '가격', '이미지 URL', '상태', '관리']} empty={!shown.length}>{shown.map((item) => <tr key={item.id}><td><b>{item.name}</b></td><td>{won(item.price)}</td><td><span className="table-url" title={item.image}>{item.image || '—'}</span></td><td><Badge tone={item.soldOut ? 'muted' : 'green'}>{item.soldOut ? '품절' : '판매중'}</Badge></td><td><div className="button-row"><button type="button" className="btn small" disabled={!online} onClick={() => toggleSoldOut(item)}>{item.soldOut ? '품절 해제' : '품절 처리'}</button><button type="button" className="btn small" disabled={!online} onClick={() => { setEditing(item); setMessage(''); }}>수정</button><button type="button" className="btn small danger" disabled={!online} onClick={() => remove(item)}>삭제</button></div></td></tr>)}</Table>
      <form key={`${active.id}-${editing?.id ?? 'new'}`} onSubmit={register} className="pane admin-form stack"><h2>{editing ? '상품 수정' : '새 상품 등록'} <small>· {active.name}</small></h2><div className="form-grid"><Fields label="상품명"><input name="name" placeholder="예) 치즈 소금빵" defaultValue={editing?.name} required /></Fields><Fields label="가격(원)"><input name="price" type="number" min="1" placeholder="4000" defaultValue={editing?.price} required /></Fields></div><div className="form-grid"><Fields label="카테고리"><select name="category" defaultValue={editing?.categoryId ?? categories[0]?.id} disabled={Boolean(editing)}>{categories.length ? categories.map((category) => <option key={category.id} value={category.id}>{category.name}</option>) : <option value="">카테고리를 먼저 만들어 주세요</option>}</select></Fields><Fields label="이미지 URL"><input name="image" type="url" placeholder="https://..." defaultValue={editing?.image} /></Fields></div><div className="button-row"><button className="btn primary" type="submit" disabled={!online || (!editing && !categories.length)}>{editing ? '수정 저장' : '상품 등록'}</button>{editing && <button className="btn" type="button" onClick={() => setEditing(null)}>수정 취소</button>}<p className="action-notice" role="status">{message}</p></div></form>
    </section></div>
  </AdminPage>;
}

export function ManageRounds({ products, bakeries, rounds, reload, online }) {
  const [picked, setPicked] = useState(null);
  const [slot, setSlot] = useState(1);
  const [date, setDate] = useState(todayString()); // 회차 날짜 (오늘 또는 이후)
  const [expanded, setExpanded] = useState(null);
  const [message, setMessage] = useState('');
  const active = bakeries.find((shop) => shop.id === picked) ?? bakeries[0];
  const goods = active ? products.filter((item) => item.bakery === active.id) : [];

  async function create(event) {
    event.preventDefault();
    if (!active) return;
    const formElement = event.currentTarget;
    const form = new FormData(formElement);
    const minimum = Number(form.get('minimum'));
    const stocks = goods.map((item) => ({ productId: item.id, maxQty: Number(form.get(`p${item.id}`)) })).filter((stock) => stock.maxQty > 0);
    if (!date || date < todayString()) { setMessage('오늘이나 이후 날짜를 골라 주세요.'); return; }
    if (rounds.some((row) => row.bakery === active.id && row.fullDate === date && row.round === slot)) { setMessage(`같은 빵집에 ${date} 해당 출발 회차가 이미 있어요.`); return; }
    if (new Date(`${date}T${SLOTS[slot].cutoff}:00`) <= new Date()) { setMessage('이미 마감 시각이 지난 회차예요. 다른 회차를 골라 주세요.'); return; }
    if (!stocks.length || stocks.reduce((sum, stock) => sum + stock.maxQty, 0) < minimum) { setMessage('상품별 최대 수량 합계를 확정 기준 이상으로 지정해 주세요.'); return; }
    try {
      const departure = `${date}T${SLOTS[slot].id}:00`;
      const created = await api.createRound({
        bakeryId: active.id,
        deliveryDate: date,
        roundNo: slot + 1,
        departureAt: departure,
        arrivalAt: addMinutes(date, SLOTS[slot].id, 90),
        minQuantity: minimum,
      });
      await api.addStocks(created.id, stocks);
      setMessage('회차를 만들었어요.');
      await reload();
    } catch {
      setMessage('회차를 만들지 못했어요. 서버와 입력값을 확인해 주세요.');
      await reload();
    }
  }

  async function closeNow(row) {
    if (!window.confirm('지금 마감할까요? 기준 수량 이상이면 확정, 아니면 불발(환불)로 처리돼요.')) return;
    try {
      await api.closeRound(row.id);
      setMessage('회차를 마감했어요.');
    } catch {
      setMessage('마감하지 못했어요. 이미 마감된 회차일 수 있어요.');
    }
    await reload();
  }

  const tone = (row) => row.rawStatus === 'CONFIRMED' ? 'green' : row.rawStatus === 'OPEN' ? 'rust' : 'muted';

  return <AdminPage title="회차 관리" english="ROUNDS" note="회차 생성 · 상품별 최대 수량 · 마감 · 확정">
    {!online && <p className="offline-note" role="status">서버에 연결하지 못했어요. 서버를 켠 뒤 새로고침해 주세요.</p>}
    <Table caption="회차 목록" headers={['날짜', '빵집', '회차', '마감 / 출발', '현재 / 기준 / 최대', '상태', '관리']} empty={!rounds.length}>{rounds.map((row) => <Fragment key={row.id}><tr><td>{row.date}</td><td><b>{brandName(row.bakery)}</b></td><td>{row.round + 1}회차</td><td>{timeOf(row.deadlineAt)} / {timeOf(row.departureAt)}</td><td><b>{row.count}</b> / {row.minimum} / {row.max}</td><td><Badge tone={tone(row)}>{row.status}</Badge></td><td><div className="button-row"><button className="btn small" type="button" aria-expanded={expanded === row.id} onClick={() => setExpanded(expanded === row.id ? null : row.id)}>상품별 수량</button>{row.rawStatus === 'OPEN' && <button className="btn small" type="button" disabled={!online} onClick={() => closeNow(row)}>지금 마감</button>}</div></td></tr>{expanded === row.id && <tr className="row-detail"><td colSpan="7">{row.stocks.length ? row.stocks.map((stock) => <span key={stock.id}>{stock.name} <b>{stock.max}개</b></span>) : '등록된 상품 수량이 없어요.'}</td></tr>}</Fragment>)}</Table>
    <p className="admin-hint">마감 시각이 되면 서버가 결제된 주문 수량을 기준으로 확정하고, 기준 미달이면 불발 처리 후 환불해요.</p>
    {active && <form className="pane admin-form stack" onSubmit={create}><h2>새 회차 만들기 <small>· {date}</small></h2>
      <div className="form-grid three"><fieldset><legend>빵집</legend><div className="button-row">{bakeries.map((shop) => <button key={shop.id} className="btn small" type="button" aria-pressed={active.id === shop.id} onClick={() => setPicked(shop.id)}>{shop.name}</button>)}</div></fieldset><Fields label="날짜"><input type="date" name="date" value={date} min={todayString()} onChange={(event) => setDate(event.target.value)} required /></Fields><fieldset><legend>회차 (대전 출발)</legend><div className="button-row">{SLOTS.map((entry, index) => <button key={entry.id} className="btn small" aria-pressed={slot === index} type="button" onClick={() => setSlot(index)}>{index + 1}회차 · {entry.id}</button>)}</div></fieldset><Fields label="확정 기준 수량"><input required defaultValue="25" type="number" min="1" name="minimum" /></Fields></div>
      <fieldset key={active.id}><legend>상품별 최대 수량 <small>0이면 해당 회차에서 판매하지 않아요.</small></legend><div className="form-grid three">{goods.map((item) => <Fields key={item.id} label={item.name}><input type="number" min="0" name={`p${item.id}`} defaultValue="20" required /></Fields>)}</div>{!goods.length && <p className="muted">이 빵집에 등록된 상품이 없어요. 먼저 상품을 등록해 주세요.</p>}</fieldset>
      <div className="button-row"><button className="btn primary" type="submit" disabled={!online}>회차 만들기</button><p className="action-notice" role="status">{message}</p></div>
    </form>}
  </AdminPage>;
}

const orderFilters = [
  ['전체', []], ['접수·확정', ['주문접수', '회차 확정']], ['준비·출발', ['빵집 준비완료', '서울 출발']], ['픽업 대기', ['픽업 대기']], ['수령완료', ['수령완료']], ['취소', ['취소']],
];
const toneForOrder = (status) => status === '수령완료' ? 'green' : status === '취소' ? 'muted' : ['서울 출발', '픽업 대기'].includes(status) ? 'rust' : 'navy';

export function ManageOrders() {
  const [rows, setRows] = useState(() => readDemo('admin-orders', adminOrders));
  const [query, setQuery] = useState('');
  const [filter, setFilter] = useState(0);
  const [selected, setSelected] = useState('OB-0003');
  const statuses = orderFilters[filter][1];
  const shown = rows.filter((item) => (!statuses.length || statuses.includes(item.status)) && `${item.id} ${item.name}`.toLowerCase().includes(query.trim().toLowerCase()));
  const detail = shown.find((row) => row.id === selected);
  const mayCancel = detail && ['주문접수', '회차 확정', '빵집 준비완료'].includes(detail.status);

  function cancel(id) {
    const next = rows.map((item) => item.id === id ? { ...item, status: '취소', points: 0 } : item);
    setRows(next);
    saveDemo('admin-orders', next);
  }

  return <AdminPage title="주문 관리" english="ORDERS" note="주문 검색 · 결제 내역 · 취소·환불">
    <div className="order-toolbar"><div className="button-row">{orderFilters.map(([label], index) => <button className="btn small" type="button" aria-pressed={filter === index} key={label} onClick={() => setFilter(index)}>{label}</button>)}</div><input type="search" aria-label="주문 검색" placeholder="주문번호 또는 회원 이름 검색" value={query} onChange={(event) => setQuery(event.target.value)} /></div>
    <Table caption="주문 목록" headers={['주문번호', '회원', '회차', '상품', '결제금액', '적립', '상태', '보기']} empty={!shown.length}>{shown.map((item) => <tr key={item.id} className={selected === item.id ? 'selected-row' : undefined}><td><b>{item.id}</b></td><td>{item.name}</td><td>{item.round}</td><td>{item.product}</td><td>{won(item.paid)}</td><td>{item.points} P</td><td><Badge tone={toneForOrder(item.status)}>{item.status}</Badge></td><td><button className="btn small" type="button" aria-label={`${item.id} 상세`} onClick={() => setSelected(item.id)}>상세</button></td></tr>)}</Table>
    {detail && <section className="pane admin-form"><div className="spread"><h2>{detail.id} 상세</h2><p className="muted">{detail.name} · {detail.round}</p></div><Facts rows={[["주문 상품", detail.product], ['결제 내역', `${won(detail.paid)} · 테스트 결제 ${detail.status === '취소' ? '취소' : '승인'}`], ['포인트', `${detail.points} P`], ['상태', detail.status]]} />{mayCancel && <div className="button-row"><button className="btn danger" type="button" onClick={() => cancel(detail.id)}>주문 취소 · 환불</button><span className="muted">시연용 주문에만 적용돼요.</span></div>}</section>}
  </AdminPage>;
}

const STATUS_LABEL = { ACTIVE: '정상', DORMANT: '휴면', SUSPENDED: '정지', WITHDRAWN: '탈퇴' };

function toRow(m) {
  return {
    id: m.id,
    name: m.name,
    email: m.email ?? '(카카오)',
    date: m.createdAt ? m.createdAt.slice(5, 10) : '',
    points: m.pointBalance,
    status: STATUS_LABEL[m.status] ?? m.status,
    history: []
  };
}

function toHistory(h) {
  return { text: `${h.createdAt.slice(5, 10)} ${h.reason ?? h.type}`, amount: h.amount };
}

export function ManageMembers() {
  const [rows, setRows] = useState([]);
const [selected, setSelected] = useState(null);
const [loadError, setLoadError] = useState('');

useEffect(() => {
  fetchMembers()
    .then((list) => setRows(list.map(toRow)))
    .catch((e) => setLoadError(e.message));
}, []);

const [history, setHistory] = useState([]);

useEffect(() => {
  let active = true;
  const load = selected == null ? Promise.resolve([]) : fetchPointHistory(selected).then((list) => list.map(toHistory));
  load
    .then((list) => { if (active) setHistory(list); })
    .catch(() => { if (active) setHistory([]); });
  return () => { active = false; };
}, [selected]);

  const [query, setQuery] = useState('');
  const [message, setMessage] = useState('');
  const shown = rows.filter((item) => `${item.name} ${item.email}`.toLowerCase().includes(query.trim().toLowerCase()));
  const detail = shown.find((item) => item.id === selected);

  async function adjust(event) {
  event.preventDefault();
  const formEl = event.currentTarget;
  const form = new FormData(formEl);
  const amount = Number(form.get('amount'));
  const reason = form.get('reason').trim();
  if (!Number.isSafeInteger(amount) || !amount || !reason) { setMessage('0이 아닌 정수와 사유를 입력해 주세요.'); return; }
  try {
    const updated = await adjustPoints(detail.id, amount, reason);
    setRows((prev) => prev.map((m) => m.id === updated.id ? toRow(updated) : m));
    const list = await fetchPointHistory(detail.id);
    setHistory(list.map(toHistory));
    setMessage('포인트를 조정했어요.');
    formEl.reset();
  } catch (e) {
    setMessage(e.message);
  }
}

  return <AdminPage title="회원 · 포인트" english="MEMBERS" note="회원 조회와 포인트 수동 조정">
    {loadError && <p className="offline-note" role="alert">회원 목록을 불러오지 못했어요. ({loadError})</p>}
    <input className="admin-search" type="search" aria-label="회원 검색" placeholder="이름 또는 이메일 검색" value={query} onChange={(event) => setQuery(event.target.value)} />
    <Table caption="회원 목록" headers={['이름', '이메일', '가입일', '보유 포인트', '상태', '관리']} empty={!shown.length}>{shown.map((member) => <tr key={member.id} className={selected === member.id ? 'selected-row' : undefined}><td><b>{member.name}</b></td><td>{member.email}</td><td>{member.date}</td><td><b>{member.points} P</b></td><td><Badge tone={member.status === '정상' ? 'green' : 'muted'}>{member.status}</Badge></td><td><button className="btn small" type="button" aria-label={`${member.name} 선택`} onClick={() => { setMessage(''); setSelected(member.id); }}>선택</button></td></tr>)}</Table>
    {detail && <div className="two-columns admin-form"><section className="pane"><h2>{detail.name}님 포인트</h2><strong className="large-value">{detail.points.toLocaleString('ko-KR')} P</strong><ul className="point-history">{history.map(({ text, amount }, index) => <li className="spread" key={index}>{text}<b>{amount > 0 ? '+' : ''}{amount} P</b></li>)}</ul>{!history.length && <p>포인트 내역이 없어요.</p>}</section><form key={detail.id} onSubmit={adjust} className="pane stack"><h2>포인트 수동 조정</h2><Fields label="조정 포인트 (차감은 앞에 -)"><input type="number" name="amount" placeholder="예) 500 또는 -200" required /></Fields><Fields label="사유"><input name="reason" placeholder="예) 오적립 정정" required /></Fields><div className="button-row"><button className="btn primary" type="submit">조정하기</button></div><p className="action-notice" role="status">{message}</p></form></div>}
  </AdminPage>;
}
