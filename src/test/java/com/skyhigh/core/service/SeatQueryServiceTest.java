package com.skyhigh.core.service;

import com.skyhigh.core.api.dto.SeatDto;
import com.skyhigh.core.domain.Seat;
import com.skyhigh.core.domain.SeatState;
import com.skyhigh.core.repository.SeatRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class SeatQueryServiceTest {

    @Test
    void getSeatMap_mapsEntitiesToDtos() {
        SeatRepository seatRepository = mock(SeatRepository.class);
        SeatQueryService service = new SeatQueryService(seatRepository);

        Seat seat = new Seat();
        seat.setSeatNumber("1A");
        seat.setSeatClass("ECONOMY");
        seat.setState(SeatState.AVAILABLE);

        when(seatRepository.findByFlightId(1L)).thenReturn(List.of(seat));

        List<SeatDto> result = service.getSeatMap(1L);

        assertEquals(1, result.size());
        SeatDto dto = result.get(0);
        assertEquals("1A", dto.seatNumber());
        assertEquals("ECONOMY", dto.seatClass());
        assertEquals(SeatState.AVAILABLE.name(), dto.state());

        verify(seatRepository).findByFlightId(1L);
    }
}

