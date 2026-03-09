package com.skyhigh.core.schedule;

import com.skyhigh.core.domain.SeatHold;
import com.skyhigh.core.domain.SeatHoldStatus;
import com.skyhigh.core.domain.Seat;
import com.skyhigh.core.domain.Flight;
import com.skyhigh.core.repository.SeatHoldRepository;
import com.skyhigh.core.service.SeatCommandService;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.Mockito.*;

class SeatHoldExpirySchedulerTest {

    @Test
    void expireHolds_callsServiceForExpiredActiveHolds() {
        SeatHoldRepository repository = mock(SeatHoldRepository.class);
        SeatCommandService commandService = mock(SeatCommandService.class);
        SeatHoldExpiryScheduler scheduler = new SeatHoldExpiryScheduler(repository, commandService);

        Seat seat = new Seat();
        Flight flight = new Flight();
        seat.setFlight(flight);

        SeatHold hold = new SeatHold();
        hold.setStatus(SeatHoldStatus.ACTIVE);
        hold.setExpiresAt(OffsetDateTime.now().minusSeconds(1));
        hold.setSeat(seat);

        when(repository.findByStatusAndExpiresAtBefore(eq(SeatHoldStatus.ACTIVE), any()))
                .thenReturn(List.of(hold));

        scheduler.expireHolds();

        verify(commandService).expireSeatHold(eq(hold), anyLong());
    }
}

