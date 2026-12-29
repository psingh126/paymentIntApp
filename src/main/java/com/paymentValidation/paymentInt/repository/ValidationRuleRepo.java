package com.paymentValidation.paymentInt.repository;

import com.paymentValidation.paymentInt.entity.ValidatorRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.util.List;
import java.util.Optional;


public interface ValidationRuleRepo extends JpaRepository<ValidatorRuleEntity, Long> {

    // A validator may have multiple parameter rows. Return the first rule in ID order.
    @Query("""
            select r from ValidatorRuleEntity r
            where r.id = (select min(v.id) from ValidatorRuleEntity v where v.validatorName = :validatorName)
            """)
    Optional<ValidatorRuleEntity> findByValidatorName(@Param("validatorName") String validatorName);

    @Override
    @Query("select r from ValidatorRuleEntity r order by r.id")
    List<ValidatorRuleEntity> findAll();

    @Query("""
            select r.validatorName from ValidatorRuleEntity r
            where r.isActive = true and r.validatorName is not null
            order by r.id
            """)
    List<String> findActiveValidatorNames();

    @Query("""
            select r from ValidatorRuleEntity r join fetch r.params
            where r.isActive = true and r.validatorName = :validatorName
            order by r.id
            """)
    List<ValidatorRuleEntity> findActiveRulesWithParams(@Param("validatorName") String validatorName);
}
