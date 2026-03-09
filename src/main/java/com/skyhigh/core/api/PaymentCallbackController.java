package com.skyhigh.core.api;

import com.skyhigh.core.api.dto.PaymentCallbackRequest;
import com.skyhigh.core.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments")
public class PaymentCallbackController {

    private final PaymentService paymentService;

    public PaymentCallbackController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/callback")
    public ResponseEntity<Void> handleCallback(@Valid @RequestBody PaymentCallbackRequest request) {
        paymentService.handlePaymentCallback(request);
        return ResponseEntity.ok().build();
    }
}

