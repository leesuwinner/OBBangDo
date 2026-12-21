package com.project.bbang.controller.partA;

import com.project.bbang.entity.partA.Bakery;
import com.project.bbang.entity.partA.SaleRound;
import com.project.bbang.entity.partA.Product;
import com.project.bbang.entity.partA.RoundStock;
import com.project.bbang.repository.partA.BakeryRepository;
import com.project.bbang.repository.partA.SaleRoundRepository;
import com.project.bbang.repository.partA.ProductRepository;
import com.project.bbang.repository.partA.RoundStockRepository;
import com.project.bbang.service.partA.RoundService;
import org.springframework.http.HttpStatus;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@RestController
public class SaleRoundController {

    private final SaleRoundRepository saleRoundRepository;
    private final BakeryRepository bakeryRepository;
    private final ProductRepository productRepository;
    private final RoundStockRepository roundStockRepository;
    private final RoundService roundService;
    private final EntityManager entityManager; // [회차 통일] D 배송 회차를 같은 번호로 만들 때 사용

    public SaleRoundController(SaleRoundRepository saleRoundRepository,
                                   BakeryRepository bakeryRepository,
                                   ProductRepository productRepository,
                                   RoundStockRepository roundStockRepository,
                               RoundService roundService,
                               EntityManager entityManager) {
        this.saleRoundRepository = saleRoundRepository;
        this.bakeryRepository = bakeryRepository;
        this.productRepository = productRepository;
        this.roundStockRepository = roundStockRepository;
        this.roundService = roundService;
        this.entityManager = entityManager;
    }

    @GetMapping("/api/rounds")
    public List<SaleRound> list() {
        return saleRoundRepository.findAll();
    }

    @GetMapping("/api/rounds/{roundId}")
    public SaleRound detail(@PathVariable Long roundId) {
        return saleRoundRepository.findById(roundId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "회차를 찾을 수 없어요"));
    }

    @GetMapping("/api/rounds/{roundId}/summary")
    public RoundSummary summary(@PathVariable Long roundId) {
        SaleRound round = saleRoundRepository.findById(roundId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "회차를 찾을 수 없어요"));
        List<RoundStock> stocks = roundStockRepository.findBySaleRoundId(roundId);
        // 달성 수량: C의 "결제 끝난 주문" 합계 (round_stock.orderedQty는 C가 올리지 않아요)
        int orderedTotal = roundService.countOrdered(roundId);
        int achievementRate = 0;
        if (round.getMinQuantity() > 0) {
            achievementRate = orderedTotal * 100 / round.getMinQuantity();
        }
        return new RoundSummary(round, stocks, orderedTotal, achievementRate);
    }

    @Transactional // [회차 통일] A 회차와 D 배송 회차가 둘 다 저장되거나 둘 다 취소되게
    @PostMapping("/api/rounds")
    public SaleRound create(@RequestBody RoundRequest request) {
        if (request.roundNo() < 1 || request.roundNo() > 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "회차 번호는 1~3이에요");
        }
        Bakery bakery = bakeryRepository.findById(request.bakeryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "빵집을 찾을 수 없어요"));
        LocalDateTime deadlineAt = request.departureAt().minusMinutes(30);
        SaleRound saved = saleRoundRepository.save(new SaleRound(
                bakery, request.deliveryDate(), request.roundNo(),
                deadlineAt, request.departureAt(), request.arrivalAt(), request.minQuantity()));
        createDeliveryRound(saved);
        return saved;
    }

    // [회차 통일] 주문의 deliveryRoundId = A 회차 번호(sale_round.id)로 정했어요.
    // D의 배송·QR 코드는 delivery_rounds 테이블에서 같은 번호를 찾기 때문에, A 회차를 만들 때 같은 번호로 한 줄 넣어요.
    // 같은 번호의 옛 시험 행이 이미 있으면 A 회차의 날짜·시각으로 덮어써요.
    // 수령 마감은 일단 "배송 당일 23:59" (팀에서 정하면 여기만 바꾸면 돼요)
    private void createDeliveryRound(SaleRound round) {
        LocalDateTime pickupDeadline = round.getDeliveryDate().atTime(23, 59);
        // JPA(EntityManager)로 넣어야 application.properties의 한국 시간 설정(hibernate.jdbc.time_zone)이 똑같이 적용돼요
        entityManager.createNativeQuery(
                        "INSERT INTO delivery_rounds (id, departure_date, departure_time, pickup_deadline) VALUES (?1, ?2, ?3, ?4) "
                                + "ON DUPLICATE KEY UPDATE departure_date = VALUES(departure_date), "
                                + "departure_time = VALUES(departure_time), pickup_deadline = VALUES(pickup_deadline)")
                .setParameter(1, round.getId())
                .setParameter(2, round.getDepartureAt().toLocalDate())
                .setParameter(3, round.getDepartureAt().toLocalTime())
                .setParameter(4, pickupDeadline)
                .executeUpdate();
    }

    // 관리자 "지금 마감": 마감 시각 전이라도 바로 확정/불발 판정
    @PostMapping("/api/rounds/{roundId}/close")
    public SaleRound close(@PathVariable Long roundId) {
        return roundService.closeNow(roundId);
    }

    @PostMapping("/api/rounds/{roundId}/stocks")
    public RoundStock addStock(@PathVariable Long roundId, @RequestBody StockRequest request) {
        if (request.maxQty() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "최대 수량은 1 이상이에요");
        }
        SaleRound round = saleRoundRepository.findById(roundId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "회차를 찾을 수 없어요"));
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "상품을 찾을 수 없어요"));
        if (!product.getBakery().getId().equals(round.getBakery().getId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이 회차의 빵집 상품이 아니에요");
        }
        return roundStockRepository.save(new RoundStock(round, product, request.maxQty()));
    }

    @Transactional
    @PostMapping("/api/rounds/{roundId}/stocks/bulk")
    public List<RoundStock> addStocks(@PathVariable Long roundId, @RequestBody List<StockRequest> requests) {
        List<RoundStock> saved = new ArrayList<>();
        for (StockRequest request : requests) {
            saved.add(addStock(roundId, request));
        }
        return saved;
    }

    public record RoundRequest(Long bakeryId, LocalDate deliveryDate, int roundNo,
                               LocalDateTime departureAt, LocalDateTime arrivalAt, int minQuantity) {}

    public record StockRequest(Long productId, int maxQty) {}

    public record RoundSummary(SaleRound round, List<RoundStock> stocks,
                               int orderedTotal, int achievementRate) {}
}