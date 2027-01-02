package com.paymentValidation.paymentInt.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "merchant_payment_requests")
public class MerchantPaymentRequestEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "end_user_id", length = 100)
    private String endUserId;

    @Column(name = "merchant_txn_reference", nullable = false, unique = true, length = 100)
    private String merchantTxnRef;

    @Column(name = "transaction_request", columnDefinition = "TEXT")
    private String transactionRequest;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public void setMerchantTxnReference(String merchantTxnReference) {
        this.merchantTxnRef = merchantTxnReference;
    }
}
