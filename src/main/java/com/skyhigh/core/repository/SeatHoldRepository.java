package com.skyhigh.core.repository;

import com.skyhigh.core.domain.SeatHold;
import com.skyhigh.core.domain.SeatHoldStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface SeatHoldRepository extends JpaRepository<SeatHold, Long> {

    @Query("select h from SeatHold h where h.seat.id = :seatId and h.status = 'ACTIVE'")
    Optional<SeatHold> findActiveBySeatId(@Param("seatId") Long seatId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select h from SeatHold h where h.id = :id")
    Optional<SeatHold> findForUpdateById(@Param("id") Long id);

    List<SeatHold> findByStatusAndExpiresAtBefore(SeatHoldStatus status, OffsetDateTime before);
}

