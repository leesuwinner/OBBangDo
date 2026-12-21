package com.project.bbang.controller.partC;

import com.project.bbang.dto.partC.cart.AddCartItemRequest;
import com.project.bbang.dto.partC.cart.CartResponse;
import com.project.bbang.dto.partC.cart.ChangeQuantityRequest;
import com.project.bbang.service.partC.CartService;
import com.project.bbang.util.LoginUserProvider;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// 장바구니 API. 4개 모두 바뀐 장바구니 전체(CartResponse)를 돌려줌
@RestController
@RequestMapping("/api/cart")
public class CartController {
    private final CartService cartService;
    private final LoginUserProvider loginUserProvider;

    public CartController(CartService cartService, LoginUserProvider loginUserProvider) {
        this.cartService = cartService;
        this.loginUserProvider = loginUserProvider;
    }

    // 내 장바구니 조회
    @GetMapping
    public CartResponse getCart() {
        Long userId = loginUserProvider.getUserId();
        return cartService.getCart(userId);
    }

    // 상품 담기
    // @Valid: AddCartItemRequest에 적은 @NotNull, @Min 검사를 실행함
    @PostMapping("/items")
    public CartResponse addItem(@Valid @RequestBody AddCartItemRequest request) {
        Long userId = loginUserProvider.getUserId();
        return cartService.addItem(userId, request);
    }

    // 수량 변경 (0이면 빼기)
    @PatchMapping("/items/{itemId}")
    public CartResponse changeQuantity(@PathVariable Long itemId, @Valid @RequestBody ChangeQuantityRequest request) {
        Long userId = loginUserProvider.getUserId();
        return cartService.changeQuantity(userId, itemId, request);
    }

    // 상품 빼기
    @DeleteMapping("/items/{itemId}")
    public CartResponse removeItem(@PathVariable Long itemId) {
        Long userId = loginUserProvider.getUserId();
        return cartService.removeItem(userId, itemId);
    }
}
