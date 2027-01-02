package com.paymentValidation.paymentInt.repository;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.paymentValidation.paymentInt.entity.MerchantPaymentRequestEntity;




public interface MerchantPaymentReqRepo extends JpaRepository<MerchantPaymentRequestEntity, Long> {
    Optional<MerchantPaymentRequestEntity> findByMerchantTxnRef(String merchantTxnRef);

    long countByEndUserIdAndCreatedAtAfter(
            String endUserId, LocalDateTime startTime);



}
