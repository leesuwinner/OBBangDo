import { useState, useEffect, useRef } from 'react';
import { getOrder, getOrderHistory, cancelOrder, getMyOrders } from '../api/orderApi.js';
import { issuePickupQr } from '../api/pickupApi.js';
import OrderLookupPage from './OrderLookupPage.jsx';

// [B] 내 주문 목록 한 줄(OrderSummaryResponse)을 주문조회 화면 모양으로 바꿔요.
function toListItem(order) {
    return {
        orderNumber: order.orderNo,
        date: order.createdAt ? `${order.createdAt.slice(5, 7)}.${order.createdAt.slice(8, 10)}` : '—',
        productName: order.statusDescription,
        totalPrice: order.payAmount,
        status: order.status,
    };
}

export default function OrderLookupContainer({ orderNumber: orderNumberFromUrl }) {

    // [B] 내 주문 목록. 주소에 ?order=가 없으면 가장 최근 주문을 보여줘요.
    const [myOrders, setMyOrders] = useState([]);
    const [listLoaded, setListLoaded] = useState(false);
    const [listError, setListError] = useState('');

    useEffect(() => {
        let active = true;
        getMyOrders()
            .then((list) => { if (active) setMyOrders(list.map(toListItem)); })
            .catch((e) => {
                if (active) setListError(e.response?.status === 401 ? '로그인하면 내 주문 목록을 볼 수 있어요.' : '주문 목록을 불러오지 못했어요.');
            })
            .finally(() => { if (active) setListLoaded(true); });
        return () => { active = false; };
    }, []);

    const orderNumber = orderNumberFromUrl || myOrders[0]?.orderNumber || '';

    function selectOrder(number) {
        window.location.href = `/orders?order=${encodeURIComponent(number)}`;
    }

    // 1. 상태 변수 선언
    const [orderDetail, setOrderDetail] = useState(null);
    const [loading, setLoading] = useState(Boolean(orderNumber));
    const [error, setError] = useState('');
    const [history, setHistory] = useState([]);

    // 신규 QR 관련 상태 변수
    const [qrImageUrl, setQrImageUrl] = useState('');
    const qrRequestingRef = useRef(null);

    
    // 주문 취소 관련 상태 관리
    const [canceling, setCanceling] = useState(false);
    const cancelRequestRef = useRef(null);

    // 2. 주문번호 변경 시 API 호출
    useEffect(() => {
        let active = true;

        if (!orderNumber) {
            return;
        }

        async function fetchOrder() {
            setLoading(true);
            setError('');
            setOrderDetail(null);
            setHistory([]);

            try {
                // 3. 실제 주문 데이터 조회
                const data = await getOrder(orderNumber);
                
                // 4. 조회한 주문 데이터 저장
                if(!active) {
                    return;
                }

                setOrderDetail(data);

                try {
                    const historyData = await getOrderHistory(orderNumber); 

                    if (active) {
                        setHistory(historyData);
                    }   
                } catch (historyError) {
                    if (active) {
                        setError(historyError.response?.data?.message ?? '주문 이력 조회에 실패했습니다.');
                    }
                }

            } catch (error) {
                // 5. API 오류 처리
                if (active) {
                    setError(
                        error.response?.data?.message
                        ?? '주문 조회에 실패했습니다.'
                    );
                }

            } finally {
                // 6. 로딩 종료
                if (active) {
                    setLoading(false);
                }
            }
        }

        fetchOrder();

        // 7. 이전 요청의 지연 응답 무시
        return () => {
            active = false;
            qrRequestingRef.current = null;
            cancelRequestRef.current = null;
        };

    }, [orderNumber]);


    // QR 이미지 URL 생성 및 메모리 관리
    useEffect(() => {
        if (!qrImageUrl) {
            return;
        }

        return () => {
            URL.revokeObjectURL(qrImageUrl);
        };

    }, [qrImageUrl]);


    async function handleRequestQr(number) {

    // 중복 요청 방지
    if (qrRequestingRef.current) {
        return;
    }

    // 요청 식별자 생성
    const request = {};
    qrRequestingRef.current = request;
    setError('');

    try {
        // 실제 QR 발급 API 호출
        const blob = await issuePickupQr(number);

        // 이미지 응답 검증
        if(!(blob instanceof Blob) || blob.type !== 'image/png' || blob.size === 0) {
            throw new Error('올바른 QR 이미지가 아닙니다.');
        }

        if (qrRequestingRef.current === request) {
            const url = URL.createObjectURL(blob);
            setQrImageUrl(url);   
        }

    } catch (error) {
        let message = 'QR 발급에 실패했습니다.';

        // Blob 오류 메시지 처리
        if (error.response?.data instanceof Blob) {
            try {
                const data = JSON.parse(
                    await error.response.data.text()
                );

                message = data.message ?? message;
            } catch {
                // JSON 변환 실패 시 기본 메시지 유지
            }
        } else {
            message = error.response?.data?.message
                ?? error.message
                ?? message;
        }

        if (qrRequestingRef.current === request) {
            setError(message);
        }

    } finally {
        if (qrRequestingRef.current === request) {
            qrRequestingRef.current = null;
        }
    }
}


async function handleCancelOrder(number) {

    // 1. 중복 요청 및 취소 가능 상태 검증
    if (cancelRequestRef.current
        || orderDetail?.orderNumber !== number
        || orderDetail?.status !== 'RECEIVED') {
        return;
    }

    // 2. 요청 식별자 생성
    const request = {};
    cancelRequestRef.current = request;

    setCanceling(true);
    setError('');

    try {
        // 3. 실제 주문 취소 API 호출
        const result = await cancelOrder(number);

        if (cancelRequestRef.current !== request) {
            return;
        }

        // C 취소 응답은 D 상세 DTO와 다르므로 그대로 저장하지 않는다.
        if (result?.orderNo !== number || result?.status !== 'CANCELED') {
            setError('취소 완료를 확인하지 못했습니다. 주문 상태를 다시 확인해 주세요.');
            return;
        }
        // C가 취소 완료를 반환했다면 D 조회가 실패해도 취소 버튼을 다시 노출하지 않는다.
        setOrderDetail(previous => previous ? { ...previous, status: result.status } : previous);

        try {
            const [detail, historyData] = await Promise.all([getOrder(number), getOrderHistory(number)]);

            if (cancelRequestRef.current === request) {
                setOrderDetail(detail);
                setHistory(historyData);
            }

        } catch {
            if (cancelRequestRef.current === request) {
                setError('주문은 취소되었지만 상세 또는 이력 갱신에 실패했습니다.');
            }
        }

    } catch (error) {
        if (cancelRequestRef.current === request) {
            setError(
                error.response?.data?.message
                ?? '주문 취소에 실패했습니다.'
            );
        }

    } finally {
        if (cancelRequestRef.current === request) {
            cancelRequestRef.current = null;
            setCanceling(false);
        }
    }
}


    // 8. 조회한 데이터를 기존 화면에 전달
    return (
        <OrderLookupPage
            orders={myOrders.length ? myOrders : (orderDetail ? [orderDetail] : [])}
            selectedOrderNumber={orderNumber}
            onSelectOrder={selectOrder}
            orderDetail={orderDetail}
            history={history}
            qrImageUrl={qrImageUrl}
            onRequestQr={handleRequestQr}
            canceling={canceling}
            onCancelOrder={handleCancelOrder}
            loading={loading || (!orderNumberFromUrl && !listLoaded)}
            error={error || listError}
            preview={false}
            guideHref="/guide"
        />
    );
}
