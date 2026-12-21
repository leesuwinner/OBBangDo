import axios from 'axios'

// 백엔드를 부르는 axios 인스턴스 하나를 C 파트 전체가 같이 씀
// baseURL '/api' → 개발할 때는 vite.config.js의 proxy가 http://localhost:8080 으로 넘겨줌
const client = axios.create({
  baseURL: '/api',
  // TODO(병합): B의 로그인이 세션 방식이면 쿠키가 같이 가도록 유지 (지금도 켜 둠)
  withCredentials: true,
})

// JSON 대신 HTML 페이지가 오면 에러로 바꿈
// 예: Spring Security가 로그인 안 된 요청을 로그인 페이지(/login)로 보내면,
//     브라우저가 따라가서 HTML을 200으로 받음 → 그대로 두면 화면이 cart.items를 읽다가 멈춤
client.interceptors.response.use((response) => {
  const contentType = String(response.headers['content-type'] ?? '')
  if (contentType.includes('text/html')) {
    const error = new Error('JSON이 아닌 HTML 응답')
    error.userMessage = '서버가 데이터 대신 다른 페이지를 보냈어요. 로그인이 필요하거나 보안 설정에 막혔을 수 있어요.'
    return Promise.reject(error)
  }
  return response
})

// 에러 메시지 꺼내기
// 백엔드 TempExceptionHandler가 { message: "..." } 형태로 돌려줌
export function errorMessage(error) {
  return error?.response?.data?.message
    ?? error?.userMessage
    ?? '요청을 처리하지 못했어요. 잠시 후 다시 시도해 주세요.'
}

export default client
