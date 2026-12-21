import client from './client.js'

// 결제 승인: 토스 successUrl로 받은 값 3개를 그대로 서버로 보냄
// 실패해도 200 + { success: false, message } 로 옴
export const confirmPayment = ({ paymentKey, orderId, amount }) =>
  client.post('/payments/confirm', { paymentKey, orderId, amount: Number(amount) }).then((res) => res.data)

// 결제 실패 기록: 토스 failUrl로 받은 값을 그대로 보냄
export const recordPaymentFail = ({ orderId, code, message }) =>
  client.post('/payments/fail', { orderId, code, message })
