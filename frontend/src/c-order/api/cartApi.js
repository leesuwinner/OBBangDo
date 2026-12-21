import client from './client.js'

// 응답이 장바구니 모양(items 배열)인지 확인
// 다른 데이터가 오면 화면이 cart.items를 읽다가 멈추니까, 여기서 에러로 바꿔서 안내 문구를 띄움
function checkCart(data) {
  if (!Array.isArray(data?.items)) {
    const error = new Error('장바구니 응답 모양이 아님')
    error.userMessage = '장바구니 정보를 제대로 받지 못했어요. 백엔드 실행 상태와 로그인·보안 설정을 확인해 주세요.'
    console.error('[장바구니 응답 확인]', data) // 실제로 무엇이 왔는지 개발자 도구 Console에서 볼 수 있게
    throw error
  }
  return data
}

// 장바구니 API (응답은 모두 바뀐 장바구니 전체 = CartResponse)
export const getCart = () => client.get('/cart').then((res) => checkCart(res.data))

export const addCartItem = (productId, quantity) =>
  client.post('/cart/items', { productId, quantity }).then((res) => checkCart(res.data))

// quantity 0을 보내면 서버가 그 상품을 뺌
export const changeQuantity = (cartItemId, quantity) =>
  client.patch(`/cart/items/${cartItemId}`, { quantity }).then((res) => checkCart(res.data))

export const removeCartItem = (cartItemId) =>
  client.delete(`/cart/items/${cartItemId}`).then((res) => checkCart(res.data))
