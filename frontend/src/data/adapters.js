// 서버가 주는 데이터를 시안 화면이 쓰는 모양으로 바꿔 주는 함수 모음이에요.
// 화면 코드(Storefront, Admin 등)는 이 모양만 알면 되고, 서버 JSON 구조는 여기서만 다뤄요.

const TONES = ['gold', 'brown', 'pink', 'green', 'peach', 'cream'];
export const toneFor = (id) => TONES[Math.abs(Number(id) || 0) % TONES.length];

// 하루 3회 출발 시각(대전 출발) · 주문 마감은 출발 30분 전
export const SLOTS = [
  { id: '11:00', cutoff: '10:30' },
  { id: '14:00', cutoff: '13:30' },
  { id: '17:00', cutoff: '16:30' },
];

const STATUS_LABELS = { OPEN: '모집중', CONFIRMED: '확정', FAILED: '기준 미달' };
export const statusLabel = (status) => STATUS_LABELS[status] ?? status ?? '';

const pad = (value) => String(value).padStart(2, '0');

export function todayString(now = new Date()) {
  return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())}`;
}

// '2026-12-17T14:00:00' -> '14:00'
export const timeOf = (iso) => (iso ? String(iso).slice(11, 16) : '');

// 날짜(YYYY-MM-DD)와 시각(HH:MM)에 분을 더해 서버가 받는 'YYYY-MM-DDTHH:MM:00'으로 만들어요.
export function addMinutes(date, time, minutes) {
  const [year, month, day] = date.split('-').map(Number);
  const [hour, minute] = time.split(':').map(Number);
  const moved = new Date(year, month - 1, day, hour, minute + minutes);
  return `${todayString(moved)}T${pad(moved.getHours())}:${pad(moved.getMinutes())}:00`;
}

export function uniqueById(list) {
  const seen = new Map();
  list.forEach((item) => {
    if (item && item.id != null && !seen.has(item.id)) seen.set(item.id, item);
  });
  return [...seen.values()];
}

// 회차 재고(round_stock)에서 상품별 수량 통계를 만들어요.
// limit: 회차당 최대 수량, sold: 누적 주문 수량, soldOut: 모집 중인 회차의 남은 수량이 0이면 true
export function buildStats(summaries) {
  const stats = new Map();
  summaries.forEach((summary) => {
    const open = summary.round?.status === 'OPEN';
    (summary.stocks ?? []).forEach((stock) => {
      const productId = stock.product?.id;
      if (productId == null) return;
      const stat = stats.get(productId) ?? { limit: 0, sold: 0, remaining: 0, hasOpen: false };
      stat.sold += stock.orderedQty ?? 0;
      if (open) {
        stat.hasOpen = true;
        stat.limit = Math.max(stat.limit, stock.maxQty ?? 0);
        stat.remaining += (stock.maxQty ?? 0) - (stock.orderedQty ?? 0);
      }
      stats.set(productId, stat);
    });
  });
  return stats;
}

export function toProduct(product, stat) {
  return {
    id: product.id,
    bakery: product.bakery?.id,
    name: product.name,
    price: product.price,
    limit: stat?.hasOpen ? stat.limit : 20, // 모집 중인 회차가 없으면 기본 20개
    sold: stat?.sold ?? 0,
    category: product.category?.name ?? '기타',
    categoryId: product.category?.id,
    tone: toneFor(product.bakery?.id),
    image: product.imageUrl ?? '',
    description: product.description ?? '',
    // 관리자가 품절 처리했거나(product.soldOut), 모집 중인 회차의 남은 수량이 0이면 품절
    soldOut: Boolean(product.soldOut) || Boolean(stat?.hasOpen && stat.remaining <= 0),
  };
}

export function toBakery(bakery, products = []) {
  const names = products.filter((product) => product.bakery === bakery.id).slice(0, 2).map((product) => product.name);
  return {
    id: bakery.id,
    name: bakery.name,
    owner: bakery.ownerName ?? '',
    serial: bakery.serialNo ?? '',
    region: bakery.region ?? '',
    tone: toneFor(bakery.id),
    description: bakery.description ?? '',
    image: bakery.imageUrl ?? '',
    active: bakery.active !== false,
    signature: names.join(', '),
  };
}

export function toCategory(category) {
  return { id: category.id, name: category.name };
}

// 서버의 회차 요약(summary) 한 건을 관리자 표의 한 줄로 바꿔요.
export function toRoundRow(summary) {
  const round = summary.round;
  const stocks = (summary.stocks ?? []).map((stock) => ({
    id: stock.id,
    productId: stock.product?.id,
    name: stock.product?.name ?? '상품',
    max: stock.maxQty ?? 0,
    ordered: stock.orderedQty ?? 0,
  }));
  return {
    id: round.id,
    fullDate: round.deliveryDate,
    date: String(round.deliveryDate ?? '').slice(5),
    bakery: round.bakery?.id,
    round: (round.roundNo ?? 1) - 1,
    deadlineAt: round.deadlineAt,
    departureAt: round.departureAt,
    count: summary.orderedTotal ?? 0,
    minimum: round.minQuantity ?? 0,
    max: stocks.reduce((sum, stock) => sum + stock.max, 0),
    rate: summary.achievementRate ?? 0,
    rawStatus: round.status,
    status: statusLabel(round.status),
    stocks,
  };
}

// 홈의 "오늘의 출발 회차" 3칸을 만들어요. 오늘 날짜 회차만 모아서 달성률을 계산해요.
export function buildDepartures(rows, today = todayString()) {
  return SLOTS.map((slot, index) => {
    const group = rows.filter((row) => row.fullDate === today && row.round === index);
    if (!group.length) return { ...slot, percent: 0, closed: false, state: 'none' };
    const ordered = group.reduce((sum, row) => sum + row.count, 0);
    const minimum = group.reduce((sum, row) => sum + row.minimum, 0);
    const percent = minimum > 0 ? Math.min(100, Math.floor((ordered * 100) / minimum)) : 0;
    const allClosed = group.every((row) => row.rawStatus !== 'OPEN');
    const confirmed = group.some((row) => row.rawStatus === 'CONFIRMED');
    const state = !allClosed ? 'open' : confirmed ? 'confirmed' : 'failed';
    return { ...slot, percent, closed: allClosed, state };
  });
}
