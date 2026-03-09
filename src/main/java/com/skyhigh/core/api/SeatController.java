package com.skyhigh.core.api;

import com.skyhigh.core.api.dto.SeatAssignmentResponse;
import com.skyhigh.core.api.dto.SeatConfirmRequest;
import com.skyhigh.core.api.dto.SeatHoldRequest;
import com.skyhigh.core.api.dto.SeatHoldResponse;
import com.skyhigh.core.service.SeatCommandService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class SeatController {

    private final SeatCommandService seatCommandService;

    public SeatController(SeatCommandService seatCommandService) {
        this.seatCommandService = seatCommandService;
    }

    @PostMapping("/flights/{flightId}/seats/{seatNumber}/hold")
    public ResponseEntity<SeatHoldResponse> holdSeat(@PathVariable Long flightId,
                                                     @PathVariable String seatNumber,
                                                     @Valid @RequestBody SeatHoldRequest request) {
        SeatHoldResponse response = seatCommandService.holdSeat(flightId, seatNumber, request.passengerId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/seat-holds/{holdId}/confirm")
    public ResponseEntity<SeatAssignmentResponse> confirmSeat(@PathVariable Long holdId,
                                                              @Valid @RequestBody SeatConfirmRequest request) {
        SeatAssignmentResponse response = seatCommandService.confirmSeat(holdId, request.checkInSessionId());
        return ResponseEntity.ok(response);
    }
}

