import apiClient from './apiClient.js';

export async function issuePickupQr(orderNumber) {

    const response = await apiClient.post(
        `/orders/${encodeURIComponent(orderNumber)}/pickup-qr`,
        null,
        {
            responseType: 'blob'
        }
    );

    return response.data;
}

export async function verifyPickupToken(token) {

    const response = await apiClient.post(
        `/admin/pickup/verify`,
        {
            token: token
        }
    );
    return response.data;
}

// 관리자 수령 결과 복구 조회
export async function recoverPickupResult(token) {

    const response = await apiClient.post(
        `/admin/pickup/recovery`,
        {token}
    );
    return response.data;
}