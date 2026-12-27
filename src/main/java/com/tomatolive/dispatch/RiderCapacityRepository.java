package com.tomatolive.dispatch;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RiderCapacityRepository extends JpaRepository<RiderCapacityEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM RiderCapacityEntity r WHERE r.riderId = :riderId")
    Optional<RiderCapacityEntity> findByIdForUpdate(@Param("riderId") UUID riderId);
}