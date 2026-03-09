package com.skyhigh.core.api;

import com.skyhigh.core.api.dto.*;
import com.skyhigh.core.service.BaggageService;
import com.skyhigh.core.service.CheckInService;
import com.skyhigh.core.service.PaymentService;
import com.skyhigh.core.service.SeatCommandService;
import com.skyhigh.core.service.SeatQueryService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class ControllersTest {

    @Test
    void flightController_delegatesToSeatQueryService() {
        SeatQueryService seatQueryService = mock(SeatQueryService.class);
        FlightController controller = new FlightController(seatQueryService);

        when(seatQueryService.getSeatMap(1L)).thenReturn(List.of());

        var response = controller.getSeatMap(1L);

        assertEquals(200, response.getStatusCode().value());
        verify(seatQueryService).getSeatMap(1L);
    }

    @Test
    void seatController_holdAndConfirmDelegatesToService() {
        SeatCommandService seatCommandService = mock(SeatCommandService.class);
        SeatController controller = new SeatController(seatCommandService);

        when(seatCommandService.holdSeat(1L, "1A", "P1"))
                .thenReturn(new SeatHoldResponse(1L, 1L, "1A", "P1", null));
        when(seatCommandService.confirmSeat(1L, 2L))
                .thenReturn(new SeatAssignmentResponse(1L, 1L, "1A", "P1", 2L, 3L, null));

        var holdResp = controller.holdSeat(1L, "1A", new SeatHoldRequest("P1"));
        var confirmResp = controller.confirmSeat(1L, new SeatConfirmRequest(2L));

        assertEquals(200, holdResp.getStatusCode().value());
        assertEquals(200, confirmResp.getStatusCode().value());
        verify(seatCommandService).holdSeat(1L, "1A", "P1");
        verify(seatCommandService).confirmSeat(1L, 2L);
    }

    @Test
    void checkInController_flowsDelegateToServices() {
        CheckInService checkInService = mock(CheckInService.class);
        BaggageService baggageService = mock(BaggageService.class);
        CheckInController controller = new CheckInController(checkInService, baggageService);

        CheckInSessionResponse session = new CheckInSessionResponse(
                1L, 1L, "P1", "IN_PROGRESS", BigDecimal.ZERO, false, null, null, null);

        when(checkInService.startCheckIn(1L, "P1")).thenReturn(session);
        when(checkInService.getCheckInSession(1L)).thenReturn(session);
        when(baggageService.addBaggage(eq(1L), any())).thenReturn(session);
        when(checkInService.finalizeCheckIn(1L)).thenReturn(session);

        var startResp = controller.startCheckIn(new CheckInStartRequest(1L, "P1"));
        var getResp = controller.getSession(1L);
        var bagResp = controller.addBaggage(1L, new AddBaggageRequest(List.of(
                new BaggageItemRequest(new BigDecimal("5.0"), null)
        )));
        var completeResp = controller.complete(1L);

        assertEquals(200, startResp.getStatusCode().value());
        assertEquals(200, getResp.getStatusCode().value());
        assertEquals(200, bagResp.getStatusCode().value());
        assertEquals(200, completeResp.getStatusCode().value());
    }

    @Test
    void paymentCallbackController_delegatesToService() {
        PaymentService paymentService = mock(PaymentService.class);
        PaymentCallbackController controller = new PaymentCallbackController(paymentService);

        var resp = controller.handleCallback(new PaymentCallbackRequest("ext", "AUTHORIZED"));

        assertEquals(200, resp.getStatusCode().value());
        verify(paymentService).handlePaymentCallback(any());
    }
}

