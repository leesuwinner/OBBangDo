import apiClient from './apiClient.js';
import paymentClient from '../c-order/api/client.js';

// [B] 내 주문 목록 (최신 주문부터). 비로그인이면 401
export async function getMyOrders() {

    const response = await apiClient.get('/orders');

    return response.data;
}

export async function getOrder(orderNumber) {

    const response = await apiClient.get(
        `/orders/${encodeURIComponent(orderNumber)}/shipping`
    );

    return response.data;
}

export async function getOrderHistory(orderNumber) {

    const response = await apiClient.get(
        `/orders/${encodeURIComponent(orderNumber)}/history`
    );

    return response.data;
}

export async function cancelOrder(orderNumber) {

    const response = await paymentClient.post(
        `/orders/${encodeURIComponent(orderNumber)}/cancel`,
        {}
    );

    return response.data;
}

export async function updateOrderStatus(orderNumber, nextStatus) {

    const response = await apiClient.patch(
        `/orders/${encodeURIComponent(orderNumber)}/status`,
        {
            nextStatus: nextStatus
        }
    );

    return response.data;
}

export async function getAdminOrder(orderNumber) {

    const response = await apiClient.get(
        `/admin/shipping/orders/${encodeURIComponent(orderNumber)}`
    );

    return response.data;
}

export async function getAdminShippingRounds() {

    const response = await apiClient.get(
        `/admin/shipping/rounds`
    );

    return response.data;
}

export async function updateDeliveryRoundStatus(deliveryRoundId, nextStatus) {

    const response = await apiClient.patch(
        `/delivery-rounds/${encodeURIComponent(deliveryRoundId)}/status`,
        {
            nextStatus: nextStatus
        }
    );

    return response.data;
}
