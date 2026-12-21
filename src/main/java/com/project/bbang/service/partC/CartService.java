package com.project.bbang.service.partC;

import com.project.bbang.dto.partC.cart.AddCartItemRequest;
import com.project.bbang.dto.partC.cart.CartItemResponse;
import com.project.bbang.dto.partC.cart.CartResponse;
import com.project.bbang.dto.partC.cart.ChangeQuantityRequest;
import com.project.bbang.entity.partC.Cart;
import com.project.bbang.entity.partC.CartItem;
import com.project.bbang.entity.partA.Product;
import com.project.bbang.repository.partC.CartItemRepository;
import com.project.bbang.repository.partC.CartRepository;
import com.project.bbang.repository.partA.ProductRepository;
import com.Portfolio.OBBangDo.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class CartService {
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;

    public CartService(CartRepository cartRepository, CartItemRepository cartItemRepository, UserRepository userRepository, ProductRepository productRepository) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }

    // 내 장바구니 조회
    @Transactional(readOnly = true)
    public CartResponse getCart(Long userId) {
        Cart cart = findCart(userId);

        List<CartItem> items = cartItemRepository.findByCartOrderByIdAsc(cart);
        List<CartItemResponse> itemResponses = new ArrayList<>();
        int itemsAmount = 0;
        for(CartItem item : items) {
            int totalPrice = item.getProduct().getPrice()*item.getQuantity();
            itemResponses.add(new CartItemResponse(
                    item.getId(),
                    item.getProduct().getId(),
                    item.getProduct().getName(),
                    item.getProduct().getPrice(),
                    item.getQuantity(),
                    totalPrice
            ));
            itemsAmount += totalPrice;
        }
        // 수수료 계산은 주문 생성과 똑같아야 해서 OrderService 한 곳에 모아둠
        int feeRate = OrderService.calculateFeeRate(itemsAmount);
        int totalAmount = OrderService.calculateTotalAmount(itemsAmount);

        return new CartResponse(itemResponses, itemsAmount, feeRate, totalAmount);
    }

    // 상품 담기. 이미 담긴 상품이면 수량을 더함
    @Transactional
    public CartResponse addItem(Long userId, AddCartItemRequest request) {
        Cart cart = findCart(userId);
        Product product = productRepository.findById(request.productId()).orElseThrow(
                () -> new IllegalArgumentException("존재하지 않는 상품입니다. productId=" + request.productId())
        );
        validateOrderable(product);

        Optional<CartItem> existing = cartItemRepository.findByCartAndProduct(cart, product);
        if (existing.isPresent()) {
            // 한 장바구니에 같은 상품은 한 줄만(UK) → 새 줄을 만들지 않고 수량만 더함
            CartItem item = existing.get();
            item.updateQuantity(item.getQuantity() + request.quantity());
        } else {
            cartItemRepository.save(new CartItem(cart, product, request.quantity()));
        }
        // 같은 클래스 안에서 부르는 거라 getCart의 readOnly는 무시되고, 지금 트랜잭션 안에서 그대로 실행됨
        return getCart(userId);
    }

    // 수량 변경. 0이면 그 상품을 뺌
    @Transactional
    public CartResponse changeQuantity(Long userId, Long cartItemId, ChangeQuantityRequest request) {
        CartItem item = findMyCartItem(userId, cartItemId);

        if (request.quantity() == 0) {
            cartItemRepository.delete(item);
        } else {
            item.updateQuantity(request.quantity());
            // 변경 감지(dirty checking): 트랜잭션이 끝날 때 UPDATE가 자동으로 나가서 save를 따로 안 불러도 됨
        }
        return getCart(userId);
    }

    // 상품 빼기
    @Transactional
    public CartResponse removeItem(Long userId, Long cartItemId) {
        CartItem item = findMyCartItem(userId, cartItemId);
        cartItemRepository.delete(item);
        return getCart(userId);
    }

    // 결제 완료 후 장바구니 비우기 (PaymentService가 호출)
    @Transactional
    public void clearCart(Long userId) {
        Cart cart = findCart(userId);
        cartItemRepository.deleteByCart(cart);
    }

    // 장바구니 만들기. 회원가입이 끝날 때 호출
    // TODO(병합): B의 회원가입 로직에서 이 메서드를 호출하도록 연결
    @Transactional
    public void createCart(Long userId) {
        if (cartRepository.findByUserId(userId).isPresent()) {
            return; // 이미 있으면 다시 만들지 않음
        }
        // getReferenceById: SELECT 없이 "id가 userId인 회원" 참조만 만듦(FK만 넣으면 되니까)
        cartRepository.save(new Cart(userRepository.getReferenceById(userId)));
    }

    // 회원의 장바구니 찾기. 장바구니는 회원가입 때 만들어지므로 없으면 버그
    private Cart findCart(Long userId) {
        return cartRepository.findByUserId(userId).orElseThrow(
                () -> new IllegalStateException("회원의 장바구니가 없습니다. userId=" + userId)
        );
    }

    // 장바구니 상품 찾기 + 내 장바구니 것인지 확인
    // itemId는 경로로 들어오니 남의 장바구니 번호를 넣을 수도 있어서 꼭 확인해야 함
    private CartItem findMyCartItem(Long userId, Long cartItemId) {
        Cart cart = findCart(userId);
        CartItem item = cartItemRepository.findById(cartItemId).orElseThrow(
                () -> new IllegalArgumentException("장바구니에 없는 상품입니다. cartItemId=" + cartItemId)
        );
        if (!item.getCart().getId().equals(cart.getId())) {
            // 남의 것이라는 사실도 알려주지 않으려고 "없는 상품"과 같은 메시지를 씀
            throw new IllegalArgumentException("장바구니에 없는 상품입니다. cartItemId=" + cartItemId);
        }
        return item;
    }

    // 주문할 수 있는 상품인지 확인 (판매 중 + 품절 아님)
    // TODO(병합): A의 Product로 교체되면 getter 이름 맞추기
    private void validateOrderable(Product product) {
        if (!product.isIs_active()) {
            throw new IllegalStateException("판매하지 않는 상품입니다: " + product.getName());
        }
        if (product.isIs_sold_out()) {
            throw new IllegalStateException("품절된 상품입니다: " + product.getName());
        }
    }
}
