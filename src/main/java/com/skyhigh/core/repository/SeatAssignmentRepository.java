package com.skyhigh.core.repository;

import com.skyhigh.core.domain.SeatAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SeatAssignmentRepository extends JpaRepository<SeatAssignment, Long> {

    Optional<SeatAssignment> findBySeatId(Long seatId);
}

