package com.skyhigh.core.api;

import com.skyhigh.core.api.dto.SeatDto;
import com.skyhigh.core.service.SeatQueryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/flights")
public class FlightController {

    private final SeatQueryService seatQueryService;

    public FlightController(SeatQueryService seatQueryService) {
        this.seatQueryService = seatQueryService;
    }

    @GetMapping("/{flightId}/seat-map")
    public ResponseEntity<List<SeatDto>> getSeatMap(@PathVariable Long flightId) {
        return ResponseEntity.ok(seatQueryService.getSeatMap(flightId));
    }
}

