package com.paymentValidation.paymentInt.repository;

import com.paymentValidation.paymentInt.entity.ValidationRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;


import java.util.List;
import java.util.Optional;


public interface ValidationRuleRepo extends JpaRepository<ValidationRuleEntity, Long> {
 Optional<ValidationRuleEntity> findByValidatorName(String validatorName);

        List<ValidationRuleEntity> findAllByIsActiveTrueOrderByPriorityAsc();

        @Query("""
                        SELECT v.validatorName
                        FROM ValidationRuleEntity v
                        WHERE v.isActive = true
                        ORDER BY v.priority ASC
                        """)
        List<String> findAllActiveValidatorNames();

        @Query(value = """
                        SELECT validator_name
                        FROM validations.validation_rules
                        WHERE is_active = TRUE
                        ORDER BY priority ASC
                        """, nativeQuery = true)
        List<String> findAllActiveValidatorNamesNative();

        @Query("""
                            select distinct vr
                            from ValidationRuleEntity vr
                            left join fetch vr.params
                            where vr.isActive = true
                            order by vr.priority ASC
                        """)
        List<ValidationRuleEntity> findActiveRulesWithParams();

        @Query("""
                            select vr
                            from ValidationRuleEntity vr
                            left join fetch vr.params
                            where vr.validatorName = :validatorName
                              and vr.isActive = true
                        """)
        List<ValidationRuleEntity> findActiveRulesWithParams(@Param("validatorName") String validatorName);

}
