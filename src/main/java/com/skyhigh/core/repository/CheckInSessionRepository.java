package com.skyhigh.core.repository;

import com.skyhigh.core.domain.CheckInSession;
import com.skyhigh.core.domain.CheckInStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CheckInSessionRepository extends JpaRepository<CheckInSession, Long> {

    Optional<CheckInSession> findByFlightIdAndPassengerId(Long flightId, String passengerId);

    List<CheckInSession> findByStatus(CheckInStatus status);
}

