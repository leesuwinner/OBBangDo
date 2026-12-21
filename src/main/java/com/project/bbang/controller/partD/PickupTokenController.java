package com.project.bbang.controller.partD;

import com.project.bbang.dto.partD.PickupTokenResponse;
import com.project.bbang.service.partD.PickupTokenService;
import com.project.bbang.service.partD.QrCodeService;
import com.google.zxing.WriterException;
import jakarta.servlet.http.HttpSession;
import lombok.AllArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/api/orders")
@AllArgsConstructor
public class PickupTokenController {
    private final PickupTokenService pickupTokenService;
    private final QrCodeService qrCodeService;

    /* 픽업 토큰 발급 */
    @PostMapping("/{orderNumber}/pickup-token")
    public ResponseEntity<PickupTokenResponse> issueToken(@PathVariable String orderNumber,
                                                            HttpSession session){
        // 세션에서 로그인 사용자 ID 획득
        Long loginUserId = (Long) session.getAttribute("loginUserId");

        // Service 호출 및 토큰 반환값 저장
        String token = pickupTokenService.issueToken(orderNumber,loginUserId);

        // 응답 DTO 생성
        PickupTokenResponse response = new PickupTokenResponse(token);

        // HTTP 응답 반환
        return ResponseEntity.ok(response);
    }

    /* QR 이미지 발급 */
    @PostMapping("/{orderNumber}/pickup-qr")
    // WriterException : QR 코드 인코딩 과정에서 발생하는 예외
    // IOException : 이미지 데이터 입출력 과정에서 발생하는 예외
    public ResponseEntity<byte[]> issueQrCode(@PathVariable String orderNumber,HttpSession session) throws IOException, WriterException {
        // 세션에서 로그인 사용자 ID 흭득
        Long loginUserId = (Long) session.getAttribute("loginUserId");

        // QR 토큰 발급
        String token = pickupTokenService.issueToken(orderNumber,loginUserId);

        // QR 이미지 생성
        byte[] qrImage = qrCodeService.generateQrCode(token);

        // PNG 이미지 응답 반환
        return ResponseEntity.ok().
                contentType(MediaType.IMAGE_PNG) // PNG 이미지 형식 지정
                .body(qrImage); // QR 이미지 바이트 배열 반환
    }
}
