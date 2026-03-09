package com.skyhigh.core.service;

import com.skyhigh.core.api.dto.CheckInSessionResponse;
import com.skyhigh.core.domain.*;
import com.skyhigh.core.exception.CheckInStateException;
import com.skyhigh.core.repository.CheckInSessionRepository;
import com.skyhigh.core.repository.FlightRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CheckInServiceTest {

    private FlightRepository flightRepository;
    private CheckInSessionRepository sessionRepository;
    private CheckInService service;

    @BeforeEach
    void setUp() {
        flightRepository = mock(FlightRepository.class);
        sessionRepository = mock(CheckInSessionRepository.class);
        service = new CheckInService(flightRepository, sessionRepository);
    }

    @Test
    void startCheckIn_createsNewSessionWhenNoneExists() {
        Long flightId = 1L;
        String passengerId = "P1";

        Flight flight = new Flight();
        when(flightRepository.findById(flightId)).thenReturn(Optional.of(flight));
        when(sessionRepository.findByFlightIdAndPassengerId(flightId, passengerId))
                .thenReturn(Optional.empty());
        when(sessionRepository.save(any(CheckInSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CheckInSessionResponse response = service.startCheckIn(flightId, passengerId);

        assertNotNull(response);
        assertEquals(passengerId, response.passengerId());
        verify(sessionRepository).save(any(CheckInSession.class));
    }

    @Test
    void finalizeCheckIn_setsStatusCompletedWhenPaymentSatisfied() {
        Long sessionId = 1L;

        CheckInSession session = new CheckInSession();
        session.setStatus(CheckInStatus.IN_PROGRESS);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));

        CheckInSessionResponse response = service.finalizeCheckIn(sessionId);

        assertEquals(CheckInStatus.COMPLETED.name(), response.status());
    }

    @Test
    void finalizeCheckIn_throwsWhenCancelled() {
        Long sessionId = 1L;

        CheckInSession session = new CheckInSession();
        session.setStatus(CheckInStatus.CANCELLED);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));

        assertThrows(CheckInStateException.class, () -> service.finalizeCheckIn(sessionId));
    }
}

