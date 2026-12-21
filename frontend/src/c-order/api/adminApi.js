import client from './client.js'

// 관리자 주문 검색 (조건은 모두 선택)
export const searchOrders = ({ status, orderNo, page = 0, size = 50 } = {}) =>
  client
    .get('/admin/orders', { params: { status: status || undefined, orderNo: orderNo || undefined, page, size } })
    .then((res) => res.data)

export const getAdminOrder = (orderNo) => client.get(`/admin/orders/${orderNo}`).then((res) => res.data)

// 관리자 취소 (사유 필수) → 결제된 주문이면 전액 환불까지
export const cancelAdminOrder = (orderNo, reason) =>
  client.post(`/admin/orders/${orderNo}/cancel`, { reason }).then((res) => res.data)

// 결제·환불 내역 전체 (최신부터)
export const getAdminPayments = ({ page = 0, size = 100 } = {}) =>
  client.get('/admin/payments', { params: { page, size } }).then((res) => res.data)
