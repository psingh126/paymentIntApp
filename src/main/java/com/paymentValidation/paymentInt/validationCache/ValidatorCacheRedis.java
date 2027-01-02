package com.paymentValidation.paymentInt.validationCache;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.paymentValidation.paymentInt.entity.ValidationRuleEntity;
import com.paymentValidation.paymentInt.entity.ValidatorRuleParamEntity;
import com.paymentValidation.paymentInt.repository.ValidationRuleRepo;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@ConditionalOnProperty(name = "validator.type", havingValue = "redis")
public class ValidatorCacheRedis implements ValidatorCache {

    private final ValidationRuleRepo validationRuleRepo;

    private final RedisTemplate<String, String> redisTemplate;
    private final ListOperations<String, String> listOperations;
    private final HashOperations<String, String, String> hashOperations;


    public ValidatorCacheRedis(RedisTemplate<String, String> redisTemplate, ValidationRuleRepo validationRuleRepo) {
        this.redisTemplate = redisTemplate;
        this.listOperations = redisTemplate.opsForList();
        this.hashOperations = redisTemplate.opsForHash();
        this.validationRuleRepo = validationRuleRepo;
    }

    public List<String> getValidatorRules() { 
        List<String> validatorRules = listOperations.range("validator-rules", 0, -1);
        if (validatorRules == null || validatorRules.isEmpty()) {
            return loadRulesFromDb();
        }
        return validatorRules;
    }

    private void setValidatorRules(List<String> validatorRules) {
        redisTemplate.delete("validator-rules");
        
        if (validatorRules != null && !validatorRules.isEmpty()) {
            listOperations.rightPushAll("validator-rules", validatorRules);
        }
    }

    public Map<String, String> getValidatorParams(String validatorName) {
        Map<String, String> paramMap = hashOperations.entries("validator-params-" + validatorName);
        if (paramMap == null || paramMap.isEmpty()) {
            return loadParamsFromDb(validatorName);
        }
        return paramMap;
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
        List<ValidationRuleEntity> validationRules = validationRuleRepo.findActiveRulesWithParams();
        
        validatorRules = validationRules.stream()
                .map(ValidationRuleEntity::getValidatorName)
                .toList();
        log.info("Validator rules loaded from DB: {}", validatorRules);

        new ValidatorCacheRedis(redisTemplate, validationRuleRepo).init();
        log.info("Validator rules saved to Redis");

        validationRules.forEach(rule -> {
            Map<String, String> paramMap = rule.getParams().stream()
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

    /**
     * Ensures the validator rules list and per-validator parameter hashes exist in Redis.
     * Rules are loaded into a temporary key and renamed atomically so readers never see
     * a partially populated list. Any validator whose parameter hash is missing is
     * reloaded from the database.
     */
    public void init() {
        List<String> validatorRules = getValidatorRules();

        for (String validatorName : validatorRules) {
            getValidatorParams(validatorName);
        }
    }

    private List<String> loadRulesFromDb() {
        List<String> validatorRules = validationRuleRepo.findAllActiveValidatorNames().stream()
                .distinct()
                .toList();
        log.info("Validator rules loaded from DB: {}", validatorRules);

        if (!validatorRules.isEmpty()) {
            String tempKey = "validator-rules:" + UUID.randomUUID();
            listOperations.rightPushAll(tempKey, validatorRules);
            redisTemplate.renameIfAbsent(tempKey, "validator-rules");
        }
        return validatorRules;
    }

    private Map<String, String> loadParamsFromDb(String validatorName) {
        Map<String, String> paramMap = validationRuleRepo.findActiveRulesWithParams(validatorName).stream()
                .findFirst()
                .map(rule -> rule.getParams().stream()
                        .collect(Collectors.toMap(
                                ValidatorRuleParamEntity::getParamName,
                                ValidatorRuleParamEntity::getParamValue)))
                .orElse(Map.of());

        if (!paramMap.isEmpty()) {
            hashOperations.putAll("validator-params-" + validatorName, paramMap);
        }
        return paramMap;
    }
}
