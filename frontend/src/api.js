// 오빵도 백엔드(Spring Boot) 호출을 한곳에 모은 파일이에요.
// 기본값 ''는 같은 주소의 /api로 보낸다는 뜻이고, vite.config.js의 프록시가 백엔드(8080)로 전달해요.
// 백엔드를 직접 부르고 싶으면 .env.local 에 VITE_API_BASE=http://localhost:8080 을 적어요.
export const API_BASE = import.meta.env.VITE_API_BASE ?? '';

async function request(path, options) {
  const response = await fetch(`${API_BASE}${path}`, options);
  if (!response.ok) {
    const error = new Error(`${response.status} ${path}`);
    error.status = response.status;
    throw error;
  }
  const text = await response.text();
  return text ? JSON.parse(text) : null;
}

const withBody = (method, body) => ({
  method,
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(body),
});

export const api = {
  // 조회
  products: () => request('/api/products'),
  rounds: () => request('/api/rounds'),
  roundSummary: (roundId) => request(`/api/rounds/${roundId}/summary`),
  // 빵집·카테고리 목록 API는 팀 서버에 있으면 쓰고, 없으면 상품 데이터에서 뽑아 써요.
  bakeries: () => request('/api/bakeries'),
  categories: () => request('/api/categories'),
  // 등록·삭제
  createProduct: (body) => request('/api/products', withBody('POST', body)),
  deleteProduct: (productId) => request(`/api/products/${productId}`, { method: 'DELETE' }),
  updateProduct: (productId, body) => request(`/api/products/${productId}`, withBody('PUT', body)),
  createCategory: (name) => request('/api/categories', withBody('POST', { name })),
  deleteCategory: (categoryId) => request(`/api/categories/${categoryId}`, { method: 'DELETE' }),
  createBakery: (body) => request('/api/bakeries', withBody('POST', body)),
  updateBakery: (bakeryId, body) => request(`/api/bakeries/${bakeryId}`, withBody('PUT', body)),
  deleteBakery: (bakeryId) => request(`/api/bakeries/${bakeryId}`, { method: 'DELETE' }),
  setSoldOut: (productId, soldOut) => request(`/api/products/${productId}/sold-out`, withBody('PATCH', { soldOut })),
  closeRound: (roundId) => request(`/api/rounds/${roundId}/close`, { method: 'POST' }),
  createRound: (body) => request('/api/rounds', withBody('POST', body)),
  addStocks: (roundId, stocks) => request(`/api/rounds/${roundId}/stocks/bulk`, withBody('POST', stocks)),
};
