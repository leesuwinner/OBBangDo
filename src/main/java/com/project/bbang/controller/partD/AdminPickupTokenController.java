package com.project.bbang.controller.partD;

import com.project.bbang.dto.partD.PickupTokenRecoveryResponse;
import com.project.bbang.dto.partD.PickupTokenVerifyRequest;
import com.project.bbang.dto.partD.PickupTokenVerifyResponse;
import com.project.bbang.service.partD.PickupTokenService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/pickup")
@AllArgsConstructor
public class AdminPickupTokenController {

    private final PickupTokenService pickupTokenService;

    /* 관리자 상품 수령 */
    @PostMapping("/verify")
    public ResponseEntity<PickupTokenVerifyResponse> verifyToken(
            @Valid @RequestBody PickupTokenVerifyRequest request,
            HttpSession session
    ) {

        Long loginUserId =
                (Long) session.getAttribute("loginUserId");

        PickupTokenVerifyResponse response =
                pickupTokenService.verifyToken(
                        request.token(),
                        loginUserId
                );

        return ResponseEntity.ok(response);
    }

    /* 관리자 상품 수령 결과 복구 조회 */
    @PostMapping("/recovery")
    public ResponseEntity<PickupTokenRecoveryResponse>
    recoverPickupResult(
            @Valid @RequestBody PickupTokenVerifyRequest request,
            HttpSession session
    ) {

        Long loginUserId =
                (Long) session.getAttribute("loginUserId");

        PickupTokenRecoveryResponse response =
                pickupTokenService.recoverPickupResult(
                        request.token(),
                        loginUserId
                );

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(response);
    }
}