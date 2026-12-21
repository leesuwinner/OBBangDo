// UI 시안 확인 전용 데이터. 실제 주문/API 응답이 아닙니다.
export const previewOrders = [
  { orderNumber: 'OB-0002', date: '11.18', productName: '통밀 깜빠뉴 외 1건', totalPrice: 16800, status: 'PICKED_UP', roundLabel: '11:00 회차' },
  { orderNumber: 'OB-0003', date: '11.19', productName: '선물용 파운드 5종 세트', totalPrice: 33600, status: 'DEPARTED', roundLabel: '14:00 회차' },
  { orderNumber: 'OB-0004', date: '11.19', productName: '시그니처 소금빵 외 1건', totalPrice: 10080, status: 'WAITING_PICKUP', roundLabel: '14:00 회차 · 대전 출발 14:00' },
  { orderNumber: 'OB-0005', date: '11.19', productName: '쿠키슈 6입 선물 상자 외 1건', totalPrice: 47040, status: 'RECEIVED', roundLabel: '17:00 회차' },
];
export const previewRounds = [
  { id: 1, date: '12-01', departureTime: '11:00', bakeryName: '가온당 베이커리', orderCount: 5, status: 'WAITING_PICKUP' },
  { id: 2, date: '12-01', departureTime: '11:00', bakeryName: '밀밭집', orderCount: 3, status: 'READY' },
  { id: 3, date: '12-01', departureTime: '14:00', bakeryName: '보리와 바다제과', orderCount: 4, status: 'CONFIRMED' },
];
export const STATUS_LABELS = {
  PENDING_PAYMENT: '결제 대기', RECEIVED: '주문접수', CONFIRMED: '회차 확정', READY: '빵집 준비완료', DEPARTED: '서울 출발', WAITING_PICKUP: '픽업 대기', PICKED_UP: '수령완료', CANCELED: '주문 취소', NOT_PICKED_UP: '미수령',
};
export const NORMAL_STEPS = ['RECEIVED', 'CONFIRMED', 'READY', 'DEPARTED', 'WAITING_PICKUP', 'PICKED_UP'];
export const money = (amount) => amount == null ? '—' : `${Number(amount).toLocaleString('ko-KR')}원`;
