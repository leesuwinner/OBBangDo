import { useCallback, useEffect, useState } from 'react'
import { Badge, Facts, Heading, Table } from '../../components/Shared.jsx'
import { cancelAdminOrder, getAdminOrder, getAdminPayments, searchOrders } from '../api/adminApi.js'
import { errorMessage } from '../api/client.js'
import { shortDateTime, STATUS_TONE, won } from '../utils/format.js'

// 상태 탭. 탭 하나에 상태가 여러 개 묶여 있음 (시안 기준)
const TABS = [
  { label: '전체', statuses: [] },
  { label: '접수·확정', statuses: ['RECEIVED', 'CONFIRMED'] },
  { label: '준비·출발', statuses: ['READY', 'DEPARTED'] },
  { label: '픽업 대기', statuses: ['WAITING_PICKUP'] },
  { label: '수령완료', statuses: ['PICKED_UP'] },
  { label: '취소', statuses: ['CANCELED'] },
]

// 관리자가 취소할 수 있는 상태 (서울 출발 전까지)
const CANCELABLE = ['PENDING_PAYMENT', 'RECEIVED', 'CONFIRMED', 'READY']

// 목록 불러오기
// 지금 백엔드 검색은 상태를 하나만 받아서, 묶인 탭은 상태마다 따로 부르고 합침
// TODO: 백엔드가 상태 여러 개 검색을 지원하면 한 번에 부르도록 바꾸기 (페이지 나누기도 그때)
async function loadOrders(statuses, orderNo) {
  if (statuses.length === 0) {
    return (await searchOrders({ orderNo })).content
  }
  const pages = await Promise.all(statuses.map((status) => searchOrders({ status, orderNo })))
  return pages
    .flatMap((page) => page.content)
    .sort((a, b) => String(b.createdAt).localeCompare(String(a.createdAt))) // 최신 주문부터
}

export default function AdminOrdersPage() {
  const [tabIndex, setTabIndex] = useState(0)
  const [keyword, setKeyword] = useState('')       // 입력 중인 검색어
  const [searchNo, setSearchNo] = useState('')     // 실제로 검색한 주문번호
  const [reloadCount, setReloadCount] = useState(0) // 취소 뒤 목록을 다시 부를 때 1씩 올림
  const [result, setResult] = useState({ key: null, orders: [], error: '' })
  const [selectedNo, setSelectedNo] = useState(null)

  // 지금 보여줘야 할 목록의 이름표. 받아 둔 결과의 이름표와 다르면 "불러오는 중"
  const queryKey = `${tabIndex}|${searchNo}|${reloadCount}`
  const loading = result.key !== queryKey
  const orders = loading ? [] : result.orders
  const error = loading ? '' : result.error

  // 탭·검색어가 바뀌면 목록을 다시 불러옴
  // setState는 응답이 온 뒤에만 부름 (ESLint react-hooks 규칙: effect 안에서 바로 setState 금지)
  useEffect(() => {
    let ignore = false // 응답이 오기 전에 탭을 또 바꾸면 늦게 온 옛 응답은 버림
    loadOrders(TABS[tabIndex].statuses, searchNo)
      .then((list) => { if (!ignore) setResult({ key: queryKey, orders: list, error: '' }) })
      .catch((e) => { if (!ignore) setResult({ key: queryKey, orders: [], error: errorMessage(e) }) })
    return () => { ignore = true }
  }, [queryKey, tabIndex, searchNo])

  const refreshList = useCallback(() => setReloadCount((count) => count + 1), [])

  function handleSearch(event) {
    event.preventDefault()
    setSearchNo(keyword.trim())
  }

  return (
    <main className="admin-page">
      <Heading title="주문 관리" english="ORDERS" note="주문 검색 · 결제 내역 · 취소·환불 (서울 출발 전까지)" />

      <div className="order-toolbar">
        <div className="button-row">
          {TABS.map((tab, index) => (
            <button key={tab.label} type="button" className="btn small" aria-pressed={index === tabIndex}
                    onClick={() => setTabIndex(index)}>
              {tab.label}
            </button>
          ))}
        </div>
        {/* TODO: 회원 이름 검색은 백엔드에 회원 이름 조건이 생기면 추가 (지금은 주문번호 정확히 일치만) */}
        <form className="obc-search" onSubmit={handleSearch}>
          <input type="search" aria-label="주문 검색" value={keyword} onChange={(e) => setKeyword(e.target.value)}
                 placeholder="주문번호 검색 (예: 20261209-K3F9Q2ZA)" />
        </form>
      </div>

      {error && <p className="action-notice">{error}</p>}

      <Table caption="주문 목록" headers={['주문번호', '회원', '회차', '주문일', '결제금액', '상태', '보기']}
             empty={!loading && orders.length === 0}>
        {loading && <tr><td colSpan={7} className="muted">불러오는 중이에요…</td></tr>}
        {!loading && orders.map((order) => (
          <tr key={order.orderNo} className={order.orderNo === selectedNo ? 'selected-row' : undefined}>
            <td><b>{order.orderNo}</b></td>
            {/* TODO(병합): 회원 이름은 B의 회원 정보, 회차 시간·빵집은 A의 회차 정보와 연결 */}
            <td>회원 #{order.userId}</td>
            <td>회차 #{order.deliveryRoundId}</td>
            <td>{shortDateTime(order.createdAt)}</td>
            <td>{won(order.payAmount)}</td>
            <td><Badge tone={STATUS_TONE[order.status]}>{order.statusDescription}</Badge></td>
            <td>
              <button type="button" className="btn small" aria-label={`${order.orderNo} 상세`}
                      onClick={() => setSelectedNo(order.orderNo)}>상세</button>
            </td>
          </tr>
        ))}
      </Table>

      {/* key를 주문번호로 주면 다른 주문을 고를 때 상세 상자가 새로 만들어짐 (이전 주문 내용이 남지 않음) */}
      {selectedNo && <OrderDetail key={selectedNo} orderNo={selectedNo} onChanged={refreshList} />}
    </main>
  )
}

// 아래 상세 상자
function OrderDetail({ orderNo, onChanged }) {
  const [detail, setDetail] = useState(null)
  const [payments, setPayments] = useState([])
  const [reason, setReason] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const [reloadCount, setReloadCount] = useState(0) // 취소 뒤 상세를 다시 부를 때 1씩 올림

  useEffect(() => {
    let ignore = false
    Promise.all([getAdminOrder(orderNo), getAdminPayments()])
      .then(([order, paymentPage]) => {
        if (ignore) return
        setDetail(order)
        // 관리자용 "주문별 결제 내역" API가 아직 없어서 전체 결제 내역에서 이 주문 것만 골라냄
        // TODO: 결제가 많아지면 주문번호로 조회하는 관리자 API 추가
        setPayments(paymentPage.content.filter((payment) => payment.orderNo === orderNo))
      })
      .catch((e) => { if (!ignore) setError(errorMessage(e)) })
    return () => { ignore = true }
  }, [orderNo, reloadCount])

  async function handleCancel() {
    if (!reason.trim()) {
      setError('취소 사유를 입력해 주세요.')
      return
    }
    if (!window.confirm(`${orderNo} 주문을 취소하고 전액 환불할까요? 되돌릴 수 없어요.`)) return
    setBusy(true)
    setError('')
    try {
      await cancelAdminOrder(orderNo, reason.trim())
      setReason('')
      setReloadCount((count) => count + 1)
      onChanged()
    } catch (e) {
      setError(errorMessage(e))
    } finally {
      setBusy(false)
    }
  }

  if (!detail) {
    return (
      <section className="pane admin-form">
        {error ? <p className="action-notice">{error}</p> : <p className="muted">불러오는 중이에요…</p>}
      </section>
    )
  }

  const cancelable = CANCELABLE.includes(detail.status)
  return (
    <section className="pane admin-form">
      <div className="spread">
        <h2>{detail.orderNo} 상세</h2>
        <p className="muted">회차 #{detail.deliveryRoundId} · {shortDateTime(detail.createdAt)}</p>
      </div>
      <Facts rows={[
        ['주문 상품', detail.items.map((item) => `${item.productName} ×${item.quantity}`).join(', ')],
        ['금액', `빵값 ${won(detail.itemsAmount)} + 수수료 ${won(detail.feeAmount)} (${detail.feeRate}%) = ${won(detail.totalAmount)}`],
        ['결제 내역', payments.length === 0 ? '결제 기록 없음' : payments.map((payment) => (
          <p key={payment.paymentId}>
            {won(payment.amount)} · {payment.method ?? '-'} · {payment.statusDescription}
            {payment.approvedAt && ` · ${shortDateTime(payment.approvedAt)}`}
            {payment.refundStatus && ` → 환불 ${won(payment.refundAmount)} (${payment.refundStatus})`}
          </p>
        ))],
        ['포인트', `적립 ${detail.earnPoint.toLocaleString('ko-KR')} P (사용은 추후 제공)`],
        ['상태', `${detail.statusDescription}${detail.cancelReason ? ` · 사유: ${detail.cancelReason} (${shortDateTime(detail.canceledAt)})` : ''}`],
      ]} />

      {error && <p className="action-notice">{error}</p>}

      {cancelable ? (
        <div className="button-row">
          <input className="obc-reason" value={reason} onChange={(e) => setReason(e.target.value)}
                 aria-label="취소 사유" placeholder="취소 사유 (필수, 예: 빵집 사정으로 준비 불가)" maxLength={200} />
          <button type="button" className="btn danger" disabled={busy} onClick={handleCancel}>
            {busy ? '처리 중…' : '주문 취소 · 환불'}
          </button>
          <span className="muted">서울 출발 전이라 관리자가 취소할 수 있어요.</span>
        </div>
      ) : (
        <p className="muted">
          {detail.status === 'CANCELED' ? '이미 취소된 주문이에요.' : '서울 출발 뒤에는 취소할 수 없어요.'}
        </p>
      )}
    </section>
  )
}
