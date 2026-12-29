package com.paymentValidation.paymentInt.validationValidatorCache;

import com.paymentValidation.paymentInt.repository.ValidationRuleRepo;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
public class ValidatorCacheRedis implements ValidatorCache {

    private static final String RULES_KEY = "validator:rules";
    private static final String PARAMS_PREFIX = "validator:params:";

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

    @PostConstruct
    public void init() {
        List<String> rules = getValidatorRules();
        for (String name : rules) {
            getValidatorParams(name);
        }
        log.info("Initialized validator cache for {} rules", rules.size());
    }

    @Override
    public List<String> getValidatorRules() {
        List<String> rules = listOperations.range(RULES_KEY, 0, -1);
        return rules == null || rules.isEmpty() ? setValidatorRules() : rules;
    }

    private List<String> setValidatorRules() {
        List<String> rules = validationRuleRepo.findActiveValidatorNames().stream()
                .filter(StringUtils::hasText)
                .distinct()
                .toList();
        if (rules.isEmpty()) {
            return rules;
        }

        // Concurrent startup must not append the same list twice.
        String pendingKey = RULES_KEY + ":" + UUID.randomUUID();
        listOperations.rightPushAll(pendingKey, rules);
        if (Boolean.FALSE.equals(redisTemplate.renameIfAbsent(pendingKey, RULES_KEY))) {
            redisTemplate.delete(pendingKey);
        }
        return rules;
    }

    @Override
    public Map<String, String> getValidatorParams(String validatorName) {
        Map<String, String> params = hashOperations.entries(PARAMS_PREFIX + validatorName);
        return params == null || params.isEmpty() ? setValidatorParams(validatorName) : params;
    }

    private Map<String, String> setValidatorParams(String validatorName) {
        Map<String, String> params = new LinkedHashMap<>();
        for (var rule : validationRuleRepo.findActiveRulesWithParams(validatorName)) {
            var param = rule.getParams();
            if (param != null && StringUtils.hasText(param.getParamName()) && param.getParamValue() != null) {
                params.put(param.getParamName(), param.getParamValue());
            }
        }
        if (!params.isEmpty()) {
            hashOperations.putAll(PARAMS_PREFIX + validatorName, params);
        }
        return params;
    }
}
