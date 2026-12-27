package com.tomatolive.orders;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
import java.util.Collection;
import java.util.List;

public interface OrderRepository extends JpaRepository<OrderEntity, UUID> {
    List<OrderEntity> findByRiderIdAndStatusIn(UUID riderId, Collection<OrderStatus> statuses);
}