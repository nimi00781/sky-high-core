package com.skyhigh.core.schedule;

import com.skyhigh.core.domain.SeatHold;
import com.skyhigh.core.domain.SeatHoldStatus;
import com.skyhigh.core.repository.SeatHoldRepository;
import com.skyhigh.core.service.SeatCommandService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;

@Component
public class SeatHoldExpiryScheduler {

    private static final Logger log = LoggerFactory.getLogger(SeatHoldExpiryScheduler.class);

    private final SeatHoldRepository seatHoldRepository;
    private final SeatCommandService seatCommandService;

    public SeatHoldExpiryScheduler(SeatHoldRepository seatHoldRepository,
                                   SeatCommandService seatCommandService) {
        this.seatHoldRepository = seatHoldRepository;
        this.seatCommandService = seatCommandService;
    }

    @Scheduled(fixedDelayString = "15000")
    public void expireHolds() {
        OffsetDateTime now = OffsetDateTime.now();
        List<SeatHold> expired = seatHoldRepository.findByStatusAndExpiresAtBefore(SeatHoldStatus.ACTIVE, now);
        for (SeatHold hold : expired) {
            try {
                Long flightId = hold.getSeat().getFlight().getId();
                seatCommandService.expireSeatHold(hold, flightId);
            } catch (Exception e) {
                log.warn("Failed to expire seat hold {}", hold.getId(), e);
            }
        }
    }
}

