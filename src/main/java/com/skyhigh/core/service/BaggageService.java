package com.skyhigh.core.service;

import com.skyhigh.core.api.dto.AddBaggageRequest;
import com.skyhigh.core.api.dto.BaggageItemRequest;
import com.skyhigh.core.api.dto.CheckInSessionResponse;
import com.skyhigh.core.domain.BaggageItem;
import com.skyhigh.core.domain.CheckInSession;
import com.skyhigh.core.domain.CheckInStatus;
import com.skyhigh.core.repository.BaggageItemRepository;
import com.skyhigh.core.repository.CheckInSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class BaggageService {

    private static final BigDecimal MAX_WEIGHT = new BigDecimal("25.0");

    private final CheckInSessionRepository checkInSessionRepository;
    private final BaggageItemRepository baggageItemRepository;
    private final PaymentService paymentService;

    public BaggageService(CheckInSessionRepository checkInSessionRepository,
                          BaggageItemRepository baggageItemRepository,
                          PaymentService paymentService) {
        this.checkInSessionRepository = checkInSessionRepository;
        this.baggageItemRepository = baggageItemRepository;
        this.paymentService = paymentService;
    }

    @Transactional
    public CheckInSessionResponse addBaggage(Long sessionId, AddBaggageRequest request) {
        CheckInSession session = checkInSessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Check-in session not found: " + sessionId));

        if (session.getStatus() == CheckInStatus.COMPLETED || session.getStatus() == CheckInStatus.CANCELLED) {
            throw new IllegalStateException("Cannot modify baggage for completed or cancelled session");
        }

        for (BaggageItemRequest itemRequest : request.items()) {
            BaggageItem item = new BaggageItem();
            item.setCheckInSession(session);
            item.setWeightKg(itemRequest.weightKg());
            item.setDescription(itemRequest.description());
            baggageItemRepository.save(item);
        }

        BigDecimal totalWeight = baggageItemRepository.findByCheckInSessionId(sessionId).stream()
                .map(BaggageItem::getWeightKg)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        session.setTotalBaggageWeight(totalWeight);

        if (totalWeight.compareTo(MAX_WEIGHT) > 0) {
            session.setRequiresAdditionalFee(true);
            session.setStatus(CheckInStatus.WAITING_FOR_PAYMENT);

            BigDecimal overLimit = totalWeight.subtract(MAX_WEIGHT);
            BigDecimal fee = overLimit.multiply(new BigDecimal("10.0"));
            paymentService.initiatePayment(session, fee);
        } else {
            session.setRequiresAdditionalFee(false);
            if (session.getStatus() == CheckInStatus.WAITING_FOR_PAYMENT) {
                session.setStatus(CheckInStatus.IN_PROGRESS);
            }
        }

        Long paymentId = session.getPayment() != null ? session.getPayment().getId() : null;
        return new CheckInSessionResponse(
                session.getId(),
                session.getFlight().getId(),
                session.getPassengerId(),
                session.getStatus().name(),
                session.getTotalBaggageWeight(),
                session.isRequiresAdditionalFee(),
                paymentId,
                null,
                null
        );
    }
}

