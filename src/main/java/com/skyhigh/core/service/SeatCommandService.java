package com.skyhigh.core.service;

import com.skyhigh.core.api.dto.SeatAssignmentResponse;
import com.skyhigh.core.api.dto.SeatHoldResponse;
import com.skyhigh.core.domain.*;
import com.skyhigh.core.exception.*;
import com.skyhigh.core.repository.*;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Service
public class SeatCommandService {

    private static final int HOLD_SECONDS = 120;

    private final FlightRepository flightRepository;
    private final SeatRepository seatRepository;
    private final SeatHoldRepository seatHoldRepository;
    private final SeatAssignmentRepository seatAssignmentRepository;
    private final CheckInSessionRepository checkInSessionRepository;

    public SeatCommandService(FlightRepository flightRepository,
                              SeatRepository seatRepository,
                              SeatHoldRepository seatHoldRepository,
                              SeatAssignmentRepository seatAssignmentRepository,
                              CheckInSessionRepository checkInSessionRepository) {
        this.flightRepository = flightRepository;
        this.seatRepository = seatRepository;
        this.seatHoldRepository = seatHoldRepository;
        this.seatAssignmentRepository = seatAssignmentRepository;
        this.checkInSessionRepository = checkInSessionRepository;
    }

    @Transactional
    @CacheEvict(cacheNames = "seatMaps", key = "#flightId")
    public SeatHoldResponse holdSeat(Long flightId, String seatNumber, String passengerId) {
        Flight flight = flightRepository.findById(flightId)
                .orElseThrow(() -> new IllegalArgumentException("Flight not found: " + flightId));

        Seat seat = seatRepository.findForUpdateByFlightAndSeatNumber(flight, seatNumber)
                .orElseThrow(() -> new IllegalArgumentException("Seat not found: " + seatNumber));

        if (seat.getState() != SeatState.AVAILABLE) {
            throw new SeatNotAvailableException("Seat not available: " + seatNumber);
        }

        seatHoldRepository.findActiveBySeatId(seat.getId())
                .filter(h -> h.getExpiresAt().isAfter(OffsetDateTime.now()))
                .ifPresent(h -> {
                    throw new SeatAlreadyHeldException("Seat already held: " + seatNumber);
                });

        SeatHold hold = new SeatHold();
        hold.setSeat(seat);
        hold.setPassengerId(passengerId);
        hold.setStatus(SeatHoldStatus.ACTIVE);
        hold.setExpiresAt(OffsetDateTime.now().plusSeconds(HOLD_SECONDS));

        seat.setState(SeatState.HELD);

        seatHoldRepository.save(hold);
        // seat state changed; versioned entity will be flushed on tx commit

        return new SeatHoldResponse(
                hold.getId(),
                seat.getId(),
                seat.getSeatNumber(),
                passengerId,
                hold.getExpiresAt()
        );
    }

    @Transactional
    @CacheEvict(cacheNames = "seatMaps", key = "#result != null ? #result.flightId() : null", condition = "#result != null")
    public SeatAssignmentResponse confirmSeat(Long holdId, Long checkInSessionId) {
        SeatHold hold = seatHoldRepository.findForUpdateById(holdId)
                .orElseThrow(() -> new IllegalArgumentException("Seat hold not found: " + holdId));

        OffsetDateTime now = OffsetDateTime.now();

        if (hold.getStatus() != SeatHoldStatus.ACTIVE) {
            throw new SeatHoldExpiredException("Seat hold not active");
        }
        if (hold.getExpiresAt().isBefore(now)) {
            throw new SeatHoldExpiredException("Seat hold expired");
        }

        Seat seat = hold.getSeat();
        if (seat.getState() != SeatState.HELD) {
            throw new SeatNotAvailableException("Seat not in HELD state");
        }

        CheckInSession session = checkInSessionRepository.findById(checkInSessionId)
                .orElseThrow(() -> new IllegalArgumentException("Check-in session not found: " + checkInSessionId));

        if (session.getStatus() == CheckInStatus.CANCELLED || session.getStatus() == CheckInStatus.COMPLETED) {
            throw new CheckInStateException("Check-in session not active");
        }

        if (session.isRequiresAdditionalFee()) {
            Payment payment = session.getPayment();
            if (payment == null || payment.getStatus() != PaymentStatus.AUTHORIZED) {
                throw new PaymentRequiredException("Additional baggage payment not completed");
            }
        }

        seatAssignmentRepository.findBySeatId(seat.getId()).ifPresent(existing -> {
            throw new SeatAlreadyConfirmedException("Seat already confirmed");
        });

        SeatAssignment assignment = new SeatAssignment();
        assignment.setSeat(seat);
        assignment.setCheckInSession(session);
        assignment.setPassengerId(hold.getPassengerId());

        seat.setState(SeatState.CONFIRMED);
        hold.setStatus(SeatHoldStatus.CONVERTED_TO_CONFIRMED);

        SeatAssignment saved = seatAssignmentRepository.save(assignment);

        return new SeatAssignmentResponse(
                saved.getId(),
                seat.getId(),
                seat.getSeatNumber(),
                saved.getPassengerId(),
                session.getId(),
                session.getFlight().getId(),
                saved.getAssignedAt()
        );
    }

    @Transactional
    @CacheEvict(cacheNames = "seatMaps", key = "#flightId")
    public void expireSeatHold(SeatHold hold, Long flightId) {
        SeatHold managedHold = seatHoldRepository.findForUpdateById(hold.getId())
                .orElse(null);
        if (managedHold == null) {
            return;
        }
        if (managedHold.getStatus() != SeatHoldStatus.ACTIVE) {
            return;
        }
        if (managedHold.getExpiresAt().isAfter(OffsetDateTime.now())) {
            return;
        }
        Seat seat = managedHold.getSeat();
        if (seat.getState() == SeatState.HELD) {
            seat.setState(SeatState.AVAILABLE);
        }
        managedHold.setStatus(SeatHoldStatus.EXPIRED);
    }
}

