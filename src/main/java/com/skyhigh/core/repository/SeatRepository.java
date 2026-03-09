package com.skyhigh.core.repository;

import com.skyhigh.core.domain.Flight;
import com.skyhigh.core.domain.Seat;
import com.skyhigh.core.domain.SeatState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Seat s where s.flight = :flight and s.seatNumber = :seatNumber")
    Optional<Seat> findForUpdateByFlightAndSeatNumber(@Param("flight") Flight flight,
                                                      @Param("seatNumber") String seatNumber);

    List<Seat> findByFlightId(Long flightId);

    long countByFlightIdAndState(Long flightId, SeatState state);
}

