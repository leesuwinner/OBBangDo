package com.project.bbang.repository.partD;

import com.project.bbang.entity.partD.PickupToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PickupTokenRepository extends JpaRepository<PickupToken, Long> {
    Optional<PickupToken> findByToken(String token);

    List<PickupToken> findAllByOrder_Id(Long orderId);

    @Query("SELECT p.order.id FROM PickupToken p WHERE p.token = :token")
    Optional<Long> findOrderIdByToken(@Param("token") String token);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PickupToken p WHERE p.token=:token")
    Optional<PickupToken> findByTokenForUpdate(@Param("token") String token);
}
