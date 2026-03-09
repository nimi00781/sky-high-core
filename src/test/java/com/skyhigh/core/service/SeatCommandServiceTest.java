package com.skyhigh.core.service;

import com.skyhigh.core.api.dto.SeatAssignmentResponse;
import com.skyhigh.core.api.dto.SeatHoldResponse;
import com.skyhigh.core.domain.*;
import com.skyhigh.core.exception.*;
import com.skyhigh.core.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SeatCommandServiceTest {

    private FlightRepository flightRepository;
    private SeatRepository seatRepository;
    private SeatHoldRepository seatHoldRepository;
    private SeatAssignmentRepository seatAssignmentRepository;
    private CheckInSessionRepository checkInSessionRepository;

    private SeatCommandService service;

    @BeforeEach
    void setUp() {
        flightRepository = mock(FlightRepository.class);
        seatRepository = mock(SeatRepository.class);
        seatHoldRepository = mock(SeatHoldRepository.class);
        seatAssignmentRepository = mock(SeatAssignmentRepository.class);
        checkInSessionRepository = mock(CheckInSessionRepository.class);

        service = new SeatCommandService(
                flightRepository,
                seatRepository,
                seatHoldRepository,
                seatAssignmentRepository,
                checkInSessionRepository
        );
    }

    @Test
    void holdSeat_successfulWhenAvailableAndNoActiveHold() {
        Long flightId = 1L;
        String seatNumber = "1A";
        String passengerId = "P1";

        Flight flight = new Flight();
        Seat seat = new Seat();
        seat.setSeatNumber(seatNumber);
        seat.setState(SeatState.AVAILABLE);

        when(flightRepository.findById(flightId)).thenReturn(Optional.of(flight));
        when(seatRepository.findForUpdateByFlightAndSeatNumber(flight, seatNumber))
                .thenReturn(Optional.of(seat));
        when(seatHoldRepository.findActiveBySeatId(null)).thenReturn(Optional.empty());

        SeatHoldResponse response = service.holdSeat(flightId, seatNumber, passengerId);

        assertNotNull(response);
        assertEquals(seatNumber, response.seatNumber());
        assertEquals(passengerId, response.passengerId());
        assertNotNull(response.expiresAt());
        assertEquals(SeatState.HELD, seat.getState());
        verify(seatHoldRepository).save(any(SeatHold.class));
    }

    @Test
    void holdSeat_throwsWhenSeatNotAvailable() {
        Long flightId = 1L;
        String seatNumber = "1A";

        Flight flight = new Flight();
        Seat seat = new Seat();
        seat.setSeatNumber(seatNumber);
        seat.setState(SeatState.CONFIRMED);

        when(flightRepository.findById(flightId)).thenReturn(Optional.of(flight));
        when(seatRepository.findForUpdateByFlightAndSeatNumber(flight, seatNumber))
                .thenReturn(Optional.of(seat));

        assertThrows(SeatNotAvailableException.class,
                () -> service.holdSeat(flightId, seatNumber, "P1"));
    }

    @Test
    void holdSeat_throwsWhenActiveHoldExists() {
        Long flightId = 1L;
        String seatNumber = "1A";

        Flight flight = new Flight();
        Seat seat = new Seat();
        seat.setSeatNumber(seatNumber);
        seat.setState(SeatState.AVAILABLE);
        seat.setFlight(flight);

        SeatHold existingHold = new SeatHold();
        existingHold.setExpiresAt(OffsetDateTime.now().plusSeconds(60));

        when(flightRepository.findById(flightId)).thenReturn(Optional.of(flight));
        when(seatRepository.findForUpdateByFlightAndSeatNumber(flight, seatNumber))
                .thenReturn(Optional.of(seat));
        when(seatHoldRepository.findActiveBySeatId(null)).thenReturn(Optional.of(existingHold));

        assertThrows(SeatAlreadyHeldException.class,
                () -> service.holdSeat(flightId, seatNumber, "P1"));
    }

    @Test
    void confirmSeat_successfulWhenHoldActiveAndSessionValid() {
        Long holdId = 10L;
        Long sessionId = 20L;

        Flight flight = new Flight();
        Seat seat = new Seat();
        seat.setState(SeatState.HELD);
        seat.setSeatNumber("1A");
        seat.setFlight(flight);

        SeatHold hold = new SeatHold();
        hold.setSeat(seat);
        hold.setPassengerId("P1");
        hold.setStatus(SeatHoldStatus.ACTIVE);
        hold.setExpiresAt(OffsetDateTime.now().plusSeconds(60));

        CheckInSession session = new CheckInSession();
        session.setStatus(CheckInStatus.IN_PROGRESS);
        session.setFlight(flight);

        SeatAssignment savedAssignment = new SeatAssignment();

        when(seatHoldRepository.findForUpdateById(holdId)).thenReturn(Optional.of(hold));
        when(checkInSessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(seatAssignmentRepository.findBySeatId(null)).thenReturn(Optional.empty());
        when(seatAssignmentRepository.save(any(SeatAssignment.class))).thenReturn(savedAssignment);

        SeatAssignmentResponse response = service.confirmSeat(holdId, sessionId);

        assertNotNull(response);
        assertEquals(sessionId, response.checkInSessionId());
        assertEquals(SeatState.CONFIRMED, seat.getState());
        assertEquals(SeatHoldStatus.CONVERTED_TO_CONFIRMED, hold.getStatus());
    }

    @Test
    void confirmSeat_throwsWhenHoldExpired() {
        Long holdId = 10L;
        Long sessionId = 20L;

        SeatHold hold = new SeatHold();
        hold.setStatus(SeatHoldStatus.ACTIVE);
        hold.setExpiresAt(OffsetDateTime.now().minusSeconds(1));

        when(seatHoldRepository.findForUpdateById(holdId)).thenReturn(Optional.of(hold));

        assertThrows(SeatHoldExpiredException.class,
                () -> service.confirmSeat(holdId, sessionId));
    }

    @Test
    void expireSeatHold_setsSeatAvailableAndStatusExpired() {
        Seat seat = new Seat();
        seat.setState(SeatState.HELD);
        SeatHold hold = new SeatHold();
        hold.setStatus(SeatHoldStatus.ACTIVE);
        hold.setExpiresAt(OffsetDateTime.now().minusSeconds(10));
        hold.setSeat(seat);

        when(seatHoldRepository.findForUpdateById(null)).thenReturn(Optional.of(hold));

        service.expireSeatHold(hold, 1L);

        assertEquals(SeatState.AVAILABLE, seat.getState());
        assertEquals(SeatHoldStatus.EXPIRED, hold.getStatus());
    }
}

