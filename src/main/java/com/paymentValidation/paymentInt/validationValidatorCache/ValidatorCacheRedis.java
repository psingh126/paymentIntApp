package com.paymentValidation.paymentInt.validationValidatorCache;

import com.paymentValidation.paymentInt.entity.ValidatorRuleEntity;
import com.paymentValidation.paymentInt.repository.ValidationRuleRepo;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;



import java.util.List;
import java.util.Map;

import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Slf4j
public class ValidatorCacheRedis implements ValidatorCache {

   
    private final ValidationRuleRepo validationRuleRepo;
    private final RedisTemplate<String, String> redisTemplate;
    private final ListOperations<String, String> listOperations;
    private final HashOperations<String, String, String> hashOperations;

    public ValidatorCacheRedis(ValidationRuleRepo validationRuleRepo, RedisTemplate<String, String> redisTemplate) {
        this.validationRuleRepo = validationRuleRepo;
        this.redisTemplate = redisTemplate;
        this.listOperations = redisTemplate.opsForList();
        this.hashOperations = redisTemplate.opsForHash();
    }

     public List<String> getValidatorRules() { 
        return listOperations.range("validator-rules", 0, -1);
    }

    private void setValidatorRules(List<String> validatorRules) {
        redisTemplate.delete("validator-rules");
        
        if (validatorRules != null && !validatorRules.isEmpty()) {
            listOperations.rightPushAll("validator-rules", validatorRules);
        }
    }

    public Map<String, String> getValidatorParams(String validatorName) {
        return hashOperations.entries("validator-params-" + validatorName);
    }

    public void setValidatorParams(String validatorName, Map<String, String> paramMap) {
        redisTemplate.delete("validator-params-" + validatorName);
        
        if (paramMap != null && !paramMap.isEmpty()) {
            hashOperations.putAll("validator-params-" + validatorName, paramMap);
        }
    }

   
    @PostConstruct
    public void initPostConstruct() {
        log.info("Initializing ValidatorCacheRedis"); 
        List<String> validatorRules = getValidatorRules();
        log.info("Validator Rules: {}", validatorRules); 

        // If validator rules have some value, then return. 
        if (validatorRules != null && !validatorRules.isEmpty()) {
            log.info("Validator rules already loaded in Redis");
            return;
        }

        // load rules & params from DB.
        List<ValidatorRuleEntity> validationRules = validationRuleRepo.findActiveRulesWithParams(null);
        
        validatorRules = validationRules.stream()
                .map(ValidatorRuleEntity::getValidatorName)
                .toList();
        log.info("Validator rules loaded from DB: {}", validatorRules);

        setValidatorRules(validatorRules);
        log.info("Validator rules saved to Redis");

        validationRules.forEach(rule -> {
            Map<String, String> paramMap = Stream.ofNullable(rule.getParams())
                    .collect(Collectors.toMap(
                            param -> param.getParamName(),
                            param -> param.getParamValue()
                    ));
            log.info("Validator params for {}: {}", rule.getValidatorName(), paramMap);
            setValidatorParams(rule.getValidatorName(), paramMap);
            log.info("Validator params for {} saved to Redis", rule.getValidatorName());
        });

        log.info("Validator data loaded from Redis");
    }
}
