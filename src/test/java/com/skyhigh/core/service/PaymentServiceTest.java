package com.skyhigh.core.service;

import com.skyhigh.core.api.dto.PaymentCallbackRequest;
import com.skyhigh.core.domain.CheckInSession;
import com.skyhigh.core.domain.CheckInStatus;
import com.skyhigh.core.domain.Payment;
import com.skyhigh.core.domain.PaymentStatus;
import com.skyhigh.core.repository.CheckInSessionRepository;
import com.skyhigh.core.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentServiceTest {

    private PaymentRepository paymentRepository;
    private CheckInSessionRepository sessionRepository;
    private PaymentService service;

    @BeforeEach
    void setUp() {
        paymentRepository = mock(PaymentRepository.class);
        sessionRepository = mock(CheckInSessionRepository.class);
        service = new PaymentService(paymentRepository, sessionRepository);
    }

    @Test
    void initiatePayment_createsPendingPayment() {
        CheckInSession session = new CheckInSession();

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> {
                    Payment p = invocation.getArgument(0);
                    p.setStatus(PaymentStatus.PENDING);
                    return p;
                });

        Payment payment = service.initiatePayment(session, new BigDecimal("30.0"));

        assertNotNull(payment.getExternalPaymentId());
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        assertEquals(CheckInStatus.WAITING_FOR_PAYMENT, session.getStatus());
    }

    @Test
    void handlePaymentCallback_authorizedUpdatesSessionStatus() {
        Payment payment = new Payment();
        payment.setStatus(PaymentStatus.PENDING);
        CheckInSession session = new CheckInSession();
        session.setStatus(CheckInStatus.WAITING_FOR_PAYMENT);
        payment.setCheckInSession(session);

        when(paymentRepository.findByExternalPaymentId("ext123"))
                .thenReturn(Optional.of(payment));

        PaymentCallbackRequest callback = new PaymentCallbackRequest("ext123", "AUTHORIZED");

        service.handlePaymentCallback(callback);

        assertEquals(PaymentStatus.AUTHORIZED, payment.getStatus());
        assertEquals(CheckInStatus.IN_PROGRESS, session.getStatus());
    }
}

