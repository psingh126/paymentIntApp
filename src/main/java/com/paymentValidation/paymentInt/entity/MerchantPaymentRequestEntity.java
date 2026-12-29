package com.paymentValidation.paymentInt.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(
        name = "merchant_payment_request",
        schema = "validations",
        catalog = "validations",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_merchant_payment_request_txn_ref",
                columnNames = "merchant_txn_ref"
        )
)
public class MerchantPaymentRequestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "end_user_id")
    private String endUserId;

    @Column(name = "merchant_txn_ref", nullable = false)
    private String merchantTxnRef;

    @Column(name = "reference_at")
    private LocalDateTime referenceAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
