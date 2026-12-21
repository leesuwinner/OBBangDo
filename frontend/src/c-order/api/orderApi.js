import client from './client.js'

// 주문 생성 → { orderNo, orderName, totalAmount, usedPoint, payAmount }
export const createOrder = (deliveryRoundId, usedPoint = 0) =>
  client.post('/orders', { deliveryRoundId, usedPoint }).then((res) => res.data)

export const getOrder = (orderNo) => client.get(`/orders/${orderNo}`).then((res) => res.data)
