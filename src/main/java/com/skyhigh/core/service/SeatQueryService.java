package com.skyhigh.core.service;

import com.skyhigh.core.api.dto.SeatDto;
import com.skyhigh.core.domain.Seat;
import com.skyhigh.core.repository.SeatRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SeatQueryService {

    private final SeatRepository seatRepository;

    public SeatQueryService(SeatRepository seatRepository) {
        this.seatRepository = seatRepository;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "seatMaps", key = "#flightId")
    public List<SeatDto> getSeatMap(Long flightId) {
        List<Seat> seats = seatRepository.findByFlightId(flightId);
        return seats.stream()
                .map(seat -> new SeatDto(
                        seat.getId(),
                        seat.getSeatNumber(),
                        seat.getSeatClass(),
                        seat.getState().name()
                ))
                .toList();
    }
}

