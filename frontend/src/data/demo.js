export const categories = ['전체', '대표메뉴', '선물세트', '케이크', '단체주문'];

export const bakeries = [
  { id: 'gaon', name: '가온당 베이커리', owner: '김가온', serial: 'SN-DJ-0001', tone: 'gold', description: '소금빵과 단팥빵이 대표인 동네 베이커리', signature: '시그니처 소금빵, 쑥 단팥 크루아상' },
  { id: 'mil', name: '밀밭집', owner: '이밀밭', serial: 'SN-DJ-0002', tone: 'brown', description: '통밀 식사빵과 선물용 구움과자', signature: '통밀 깜빠뉴, 선물용 파운드 5종 세트' },
  { id: 'bori', name: '보리와 바다제과', owner: '박보리', serial: 'SN-DJ-0003', tone: 'pink', description: '생과일 케이크와 쿠키슈', signature: '생딸기 생크림 케이크, 쿠키슈 6입' },
];

export const products = [
  { id: 'salt', bakery: 'gaon', name: '시그니처 소금빵', price: 3800, limit: 40, sold: 312, category: '대표메뉴', tone: 'gold', badge: 'BEST', image: 'https://example.com/img/salt-bread' },
  { id: 'mugwort', bakery: 'gaon', name: '쑥 단팥 크루아상', price: 4500, limit: 30, sold: 241, category: '대표메뉴', tone: 'green', image: 'https://example.com/img/ssuk' },
  { id: 'campagne', bakery: 'mil', name: '통밀 깜빠뉴', price: 7200, limit: 20, sold: 158, category: '대표메뉴', tone: 'brown' },
  { id: 'pound', bakery: 'mil', name: '선물용 파운드 5종 세트', price: 28000, limit: 15, sold: 97, category: '선물세트', tone: 'peach', badge: '선물' },
  { id: 'cake', bakery: 'bori', name: '생딸기 생크림 케이크 1호', price: 38000, limit: 10, sold: 84, category: '케이크', tone: 'pink', badge: '케이크' },
  { id: 'cookie', bakery: 'bori', name: '쿠키슈 6입 선물 상자', price: 15000, limit: 20, sold: 133, category: '선물세트', tone: 'cream', badge: '선물' },
  { id: 'salt-box', bakery: 'gaon', name: '소금빵 12입 박스', price: 42000, limit: 10, sold: 61, category: '단체주문', tone: 'gold', badge: '단체', soldOut: true, image: 'https://example.com/img/salt-box' },
  { id: 'morning', bakery: 'mil', name: '모닝빵 30입 회식 세트', price: 24000, limit: 8, sold: 48, category: '단체주문', tone: 'brown', badge: '단체' },
];

// 서버에 연결하지 못했을 때 보여주는 시안용 기본 회차 (state: open 모집중 · confirmed 확정 · failed 기준 미달 · none 미개설)
export const departures = [
  { id: '11:00', cutoff: '10:30', percent: 100, closed: true, state: 'confirmed' },
  { id: '14:00', cutoff: '13:30', percent: 82, closed: false, state: 'open' },
  { id: '17:00', cutoff: '16:30', percent: 31, closed: false, state: 'open' },
];

export const steps = [
  ['회차 고르기', '11:00 · 14:00 · 17:00 중 받고 싶은 회차를 골라요.'],
  ['빵 담고 결제', '장바구니에 담고 테스트 결제로 주문을 마쳐요.'],
  ['회차 확정 후 KTX 운반', '기준 수량을 채워 출발이 확정되면 빵집이 준비해 서울로 보내요.'],
  ['서울역 픽업', '도착 알림을 받으면 QR을 보여주고 당일 수령해요.'],
];

export const initialCart = [
  { key: '14:00:salt', id: 'salt', round: '14:00', qty: 6 },
  { key: '14:00:mugwort', id: 'mugwort', round: '14:00', qty: 4 },
];

export const adminRounds = [
  ['gaon', 0, 40, 40, [40, 30, 10], '확정'], ['gaon', 1, 33, 40, [40, 30, 10]],
  ['gaon', 2, 12, 40, [40, 30, 10]], ['mil', 1, 18, 25, [20, 15, 8]],
  ['bori', 1, 9, 15, [10, 20]], ['mil', 2, 6, 25, [20, 15, 8]],
].map(([bakery, round, count, minimum, quantities, status = '모집중'], i) => ({ id: `R${i + 1}`, date: '12-01', bakery, round, count, minimum, quantities, status }));

export const adminOrders = [
  ['김민지', '11:00 · 가온당', '시그니처 소금빵 ×6 외 1건', 33600, 336, '서울 출발'],
  ['이준호', '14:00 · 밀밭집', '통밀 깜빠뉴 ×2', 16100, 161, '회차 확정'],
  ['박서연', '14:00 · 보리와 바다', '쿠키슈 6입 선물 상자 ×1', 16800, 168, '주문접수'],
  ['최도윤', '11:00 · 가온당', '소금빵 12입 박스 ×1', 47040, 470, '픽업 대기'],
  ['정하은', '17:00 · 가온당', '쑥 단팥 크루아상 ×4', 20160, 201, '주문접수'],
  ['한지우', '11:00 · 밀밭집', '선물용 파운드 5종 세트 ×1', 31360, 313, '수령완료'],
].map(([name, round, product, paid, points, status], i) => ({ id: `OB-000${i + 1}`, name, round, product, paid, points, status }));

export const members = [
  ['김민지', 'minji', '11-12', 336], ['이준호', 'junho', '11-15', 161], ['박서연', 'seoyeon', '11-20', 0],
  ['최도윤', 'doyun', '11-08', 470], ['정하은', 'haeun', '11-25', 201, '정지'],
].map(([name, id, date, points, status = '정상']) => ({ name, id, email: `${id}@example.com`, date, points, status, history: points ? [{ text: '11-30 주문 적립', amount: points }] : [] }));

// 빵집 이름 조회: 서버에서 불러온 빵집 목록으로 교체할 수 있어요 (App.jsx가 불러온 뒤 setBakeries 호출)
let currentBakeries = bakeries;
export const setBakeries = (list) => { currentBakeries = list; };
export const brandName = (id) => currentBakeries.find((bakery) => bakery.id === id)?.name ?? '';
export const won = (value) => `${value.toLocaleString('ko-KR')}원`;
export const selectedRound = () => readDemo('round', '14:00');

export function readDemo(key, fallback) {
  try {
    return JSON.parse(sessionStorage.getItem(`obbangdo-v1:${key}`)) ?? fallback;
  } catch {
    return fallback;
  }
}

export function saveDemo(key, value) {
  try {
    sessionStorage.setItem(`obbangdo-v1:${key}`, JSON.stringify(value));
  } catch {
    // The current page can still show its in-memory preview state.
  }
}
