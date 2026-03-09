package com.skyhigh.core.api;

import com.skyhigh.core.api.dto.AddBaggageRequest;
import com.skyhigh.core.api.dto.CheckInSessionResponse;
import com.skyhigh.core.api.dto.CheckInStartRequest;
import com.skyhigh.core.service.BaggageService;
import com.skyhigh.core.service.CheckInService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checkins")
public class CheckInController {

    private final CheckInService checkInService;
    private final BaggageService baggageService;

    public CheckInController(CheckInService checkInService,
                             BaggageService baggageService) {
        this.checkInService = checkInService;
        this.baggageService = baggageService;
    }

    @PostMapping
    public ResponseEntity<CheckInSessionResponse> startCheckIn(@Valid @RequestBody CheckInStartRequest request) {
        CheckInSessionResponse response = checkInService.startCheckIn(request.flightId(), request.passengerId());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{sessionId}")
    public ResponseEntity<CheckInSessionResponse> getSession(@PathVariable Long sessionId) {
        return ResponseEntity.ok(checkInService.getCheckInSession(sessionId));
    }

    @PostMapping("/{sessionId}/baggage")
    public ResponseEntity<CheckInSessionResponse> addBaggage(@PathVariable Long sessionId,
                                                             @Valid @RequestBody AddBaggageRequest request) {
        CheckInSessionResponse response = baggageService.addBaggage(sessionId, request);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{sessionId}/complete")
    public ResponseEntity<CheckInSessionResponse> complete(@PathVariable Long sessionId) {
        CheckInSessionResponse response = checkInService.finalizeCheckIn(sessionId);
        return ResponseEntity.ok(response);
    }
}

