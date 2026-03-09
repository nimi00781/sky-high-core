package com.skyhigh.core.service;

import com.skyhigh.core.api.dto.CheckInSessionResponse;
import com.skyhigh.core.domain.*;
import com.skyhigh.core.exception.CheckInStateException;
import com.skyhigh.core.repository.CheckInSessionRepository;
import com.skyhigh.core.repository.FlightRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckInService {

    private final FlightRepository flightRepository;
    private final CheckInSessionRepository checkInSessionRepository;

    public CheckInService(FlightRepository flightRepository,
                          CheckInSessionRepository checkInSessionRepository) {
        this.flightRepository = flightRepository;
        this.checkInSessionRepository = checkInSessionRepository;
    }

    @Transactional
    public CheckInSessionResponse startCheckIn(Long flightId, String passengerId) {
        Flight flight = flightRepository.findById(flightId)
                .orElseThrow(() -> new IllegalArgumentException("Flight not found: " + flightId));

        // Simple rule: reuse existing non-completed session if present
        CheckInSession existing = checkInSessionRepository.findByFlightIdAndPassengerId(flightId, passengerId)
                .orElse(null);
        if (existing != null && existing.getStatus() != CheckInStatus.COMPLETED
                && existing.getStatus() != CheckInStatus.CANCELLED) {
            return toResponse(existing);
        }

        CheckInSession session = new CheckInSession();
        session.setFlight(flight);
        session.setPassengerId(passengerId);
        session.setStatus(CheckInStatus.IN_PROGRESS);

        CheckInSession saved = checkInSessionRepository.save(session);
        return toResponse(saved);
    }

    @Transactional
    public CheckInSessionResponse finalizeCheckIn(Long sessionId) {
        CheckInSession session = checkInSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Check-in session not found: " + sessionId));

        if (session.getStatus() == CheckInStatus.COMPLETED) {
            return toResponse(session);
        }
        if (session.getStatus() == CheckInStatus.CANCELLED) {
            throw new CheckInStateException("Cannot finalize cancelled session");
        }
        if (session.isRequiresAdditionalFee()) {
            Payment payment = session.getPayment();
            if (payment == null || payment.getStatus() != PaymentStatus.AUTHORIZED) {
                throw new CheckInStateException("Payment not completed");
            }
        }

        session.setStatus(CheckInStatus.COMPLETED);
        return toResponse(session);
    }

    @Transactional(readOnly = true)
    public CheckInSessionResponse getCheckInSession(Long sessionId) {
        CheckInSession session = checkInSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Check-in session not found: " + sessionId));
        return toResponse(session);
    }

    private CheckInSessionResponse toResponse(CheckInSession session) {
        Long paymentId = session.getPayment() != null ? session.getPayment().getId() : null;
        return new CheckInSessionResponse(
                session.getId(),
                session.getFlight().getId(),
                session.getPassengerId(),
                session.getStatus().name(),
                session.getTotalBaggageWeight(),
                session.isRequiresAdditionalFee(),
                paymentId,
                null,
                null
        );
    }
}

