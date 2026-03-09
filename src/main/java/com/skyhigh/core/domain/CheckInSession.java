package com.skyhigh.core.domain;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Objects;

@Entity
@Table(name = "checkin_session",
        uniqueConstraints = @UniqueConstraint(name = "uk_checkin_flight_passenger",
                columnNames = {"flight_id", "passenger_id"}))
public class CheckInSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_id", nullable = false)
    private Flight flight;

    @Column(name = "passenger_id", nullable = false, length = 64)
    private String passengerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private CheckInStatus status = CheckInStatus.IN_PROGRESS;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "total_baggage_weight", nullable = false, precision = 5, scale = 2)
    private BigDecimal totalBaggageWeight = BigDecimal.ZERO;

    @Column(name = "requires_additional_fee", nullable = false)
    private boolean requiresAdditionalFee;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payment_id")
    private Payment payment;

    @PrePersist
    void prePersist() {
        OffsetDateTime now = OffsetDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Flight getFlight() {
        return flight;
    }

    public void setFlight(Flight flight) {
        this.flight = flight;
    }

    public String getPassengerId() {
        return passengerId;
    }

    public void setPassengerId(String passengerId) {
        this.passengerId = passengerId;
    }

    public CheckInStatus getStatus() {
        return status;
    }

    public void setStatus(CheckInStatus status) {
        this.status = status;
    }

    public BigDecimal getTotalBaggageWeight() {
        return totalBaggageWeight;
    }

    public void setTotalBaggageWeight(BigDecimal totalBaggageWeight) {
        this.totalBaggageWeight = totalBaggageWeight;
    }

    public boolean isRequiresAdditionalFee() {
        return requiresAdditionalFee;
    }

    public void setRequiresAdditionalFee(boolean requiresAdditionalFee) {
        this.requiresAdditionalFee = requiresAdditionalFee;
    }

    public Payment getPayment() {
        return payment;
    }

    public void setPayment(Payment payment) {
        this.payment = payment;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CheckInSession that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}

