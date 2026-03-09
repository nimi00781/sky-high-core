package com.skyhigh.core.service;

import com.skyhigh.core.api.dto.PaymentCallbackRequest;
import com.skyhigh.core.domain.CheckInSession;
import com.skyhigh.core.domain.CheckInStatus;
import com.skyhigh.core.domain.Payment;
import com.skyhigh.core.domain.PaymentStatus;
import com.skyhigh.core.repository.CheckInSessionRepository;
import com.skyhigh.core.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final CheckInSessionRepository checkInSessionRepository;

    public PaymentService(PaymentRepository paymentRepository,
                          CheckInSessionRepository checkInSessionRepository) {
        this.paymentRepository = paymentRepository;
        this.checkInSessionRepository = checkInSessionRepository;
    }

    @Transactional
    public Payment initiatePayment(CheckInSession session, BigDecimal amount) {
        Payment payment = new Payment();
        payment.setCheckInSession(session);
        payment.setAmount(amount);
        payment.setCurrency("USD");
        payment.setStatus(PaymentStatus.PENDING);
        payment.setExternalPaymentId(UUID.randomUUID().toString());

        Payment saved = paymentRepository.save(payment);
        session.setPayment(saved);
        session.setStatus(CheckInStatus.WAITING_FOR_PAYMENT);

        // In a real system, an external payment service would be called here.
        return saved;
    }

    @Transactional
    public void handlePaymentCallback(PaymentCallbackRequest callback) {
        Payment payment = paymentRepository.findByExternalPaymentId(callback.externalPaymentId())
                .orElseThrow(() -> new IllegalArgumentException("Payment not found for external id"));

        String status = callback.status().toUpperCase();
        if ("AUTHORIZED".equals(status) || "SUCCESS".equals(status)) {
            payment.setStatus(PaymentStatus.AUTHORIZED);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
        }
        payment.setCompletedAt(OffsetDateTime.now());

        CheckInSession session = payment.getCheckInSession();
        if (payment.getStatus() == PaymentStatus.AUTHORIZED
                && session.getStatus() == CheckInStatus.WAITING_FOR_PAYMENT) {
            session.setStatus(CheckInStatus.IN_PROGRESS);
        }
    }
}

