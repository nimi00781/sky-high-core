package com.skyhigh.core.service;

import com.skyhigh.core.api.dto.AddBaggageRequest;
import com.skyhigh.core.api.dto.BaggageItemRequest;
import com.skyhigh.core.api.dto.CheckInSessionResponse;
import com.skyhigh.core.domain.BaggageItem;
import com.skyhigh.core.domain.CheckInSession;
import com.skyhigh.core.domain.CheckInStatus;
import com.skyhigh.core.domain.Payment;
import com.skyhigh.core.repository.BaggageItemRepository;
import com.skyhigh.core.repository.CheckInSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BaggageServiceTest {

    private CheckInSessionRepository sessionRepository;
    private BaggageItemRepository baggageItemRepository;
    private PaymentService paymentService;
    private BaggageService service;

    @BeforeEach
    void setUp() {
        sessionRepository = mock(CheckInSessionRepository.class);
        baggageItemRepository = mock(BaggageItemRepository.class);
        paymentService = mock(PaymentService.class);
        service = new BaggageService(sessionRepository, baggageItemRepository, paymentService);
    }

    @Test
    void addBaggage_withoutOverweight_staysInProgress() {
        Long sessionId = 1L;
        CheckInSession session = new CheckInSession();
        session.setStatus(CheckInStatus.IN_PROGRESS);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(baggageItemRepository.findByCheckInSessionId(sessionId))
                .thenReturn(List.of(baggageItemWithWeight("10.0"), baggageItemWithWeight("5.0")));

        AddBaggageRequest request = new AddBaggageRequest(
                List.of(new BaggageItemRequest(new BigDecimal("10.0"), null),
                        new BaggageItemRequest(new BigDecimal("5.0"), null))
        );

        CheckInSessionResponse response = service.addBaggage(sessionId, request);

        assertEquals(CheckInStatus.IN_PROGRESS.name(), response.status());
        assertFalse(response.requiresAdditionalFee());
        verify(paymentService, never()).initiatePayment(any(), any());
    }

    @Test
    void addBaggage_overweight_triggersPayment() {
        Long sessionId = 1L;
        CheckInSession session = new CheckInSession();
        session.setStatus(CheckInStatus.IN_PROGRESS);

        when(sessionRepository.findById(sessionId)).thenReturn(Optional.of(session));
        when(baggageItemRepository.findByCheckInSessionId(sessionId))
                .thenReturn(List.of(baggageItemWithWeight("20.0"), baggageItemWithWeight("10.0")));

        AddBaggageRequest request = new AddBaggageRequest(
                List.of(new BaggageItemRequest(new BigDecimal("20.0"), null),
                        new BaggageItemRequest(new BigDecimal("10.0"), null))
        );

        when(paymentService.initiatePayment(eq(session), any())).thenReturn(new Payment());

        CheckInSessionResponse response = service.addBaggage(sessionId, request);

        assertEquals(CheckInStatus.WAITING_FOR_PAYMENT.name(), response.status());
        assertTrue(response.requiresAdditionalFee());
        verify(paymentService).initiatePayment(eq(session), any());
    }

    private BaggageItem baggageItemWithWeight(String weight) {
        BaggageItem item = new BaggageItem();
        item.setWeightKg(new BigDecimal(weight));
        return item;
    }
}

