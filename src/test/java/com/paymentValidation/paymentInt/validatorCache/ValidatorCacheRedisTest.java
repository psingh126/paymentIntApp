package com.paymentValidation.paymentInt.validatorCache;

import com.paymentValidation.paymentInt.validationValidatorCache.ValidatorCache;
import com.paymentValidation.paymentInt.validationValidatorCache.ValidatorCacheRedis;
import com.paymentValidation.paymentInt.entity.ValidatorRuleEntity;
import com.paymentValidation.paymentInt.entity.ValidatorRuleParamEntity;
import com.paymentValidation.paymentInt.repository.ValidationRuleRepo;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.ArgumentMatchers.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ValidatorCacheRedisTest {

    @Mock ValidationRuleRepo repository;
    @Mock RedisTemplate<String, String> template;
    @Mock ListOperations<String, String> lists;
    @Mock HashOperations<String, String, String> hashes;

    @Test
    void readsOrderedRulesAndParametersFromInjectedTemplate() {
        when(template.opsForList()).thenReturn(lists);
        when(template.<String, String>opsForHash()).thenReturn(hashes);
        when(lists.range("validator:rules", 0, -1)).thenReturn(List.of("currency", "amount"));
        when(hashes.entries("validator:params:amount")).thenReturn(Map.of("min", "1"));

        ValidatorCache cache = new ValidatorCacheRedis(repository, template);

        assertEquals(List.of("currency", "amount"), cache.getValidatorRules());
        assertEquals(Map.of("min", "1"), cache.getValidatorParams("amount"));
        verifyNoInteractions(repository);
    }

    @Test
    void loadsAndCachesMissingRulesAndParams() {
        when(template.opsForList()).thenReturn(lists);
        when(template.<String, String>opsForHash()).thenReturn(hashes);
        when(repository.findActiveValidatorNames()).thenReturn(List.of("amount", "amount"));
        var param = new ValidatorRuleParamEntity();
        param.setParamName("min");
        param.setParamValue("1");
        var rule = new ValidatorRuleEntity();
        rule.setParams(param);
        when(repository.findActiveRulesWithParams("amount")).thenReturn(List.of(rule));
        when(template.renameIfAbsent(anyString(), eq("validator:rules"))).thenReturn(true);

        var cache = new ValidatorCacheRedis(repository, template);
        assertEquals(List.of("amount"), cache.getValidatorRules());
        assertEquals(Map.of("min", "1"), cache.getValidatorParams("amount"));
        verify(lists).rightPushAll(startsWith("validator:rules:"), eq(List.of("amount")));
        verify(hashes).putAll("validator:params:amount", Map.of("min", "1"));
    }

    @Test
    void initializesMissingRulesAndParamsOnStartup() {
        when(template.opsForList()).thenReturn(lists);
        when(template.<String, String>opsForHash()).thenReturn(hashes);
        when(lists.range("validator:rules", 0, -1)).thenReturn(null);
        when(repository.findActiveValidatorNames()).thenReturn(List.of("amount"));
        when(template.renameIfAbsent(anyString(), eq("validator:rules"))).thenReturn(true);
        when(hashes.entries("validator:params:amount")).thenReturn(null);
        var param = new ValidatorRuleParamEntity();
        param.setParamName("min");
        param.setParamValue("5");
        var rule = new ValidatorRuleEntity();
        rule.setParams(param);
        when(repository.findActiveRulesWithParams("amount")).thenReturn(List.of(rule));

        new ValidatorCacheRedis(repository, template).init();

        verify(lists).rightPushAll(startsWith("validator:rules:"), eq(List.of("amount")));
        verify(hashes).putAll("validator:params:amount", Map.of("min", "5"));
    }

    @Test
    void checksEachParameterHashWhenRulesAlreadyExist() {
        when(template.opsForList()).thenReturn(lists);
        when(template.<String, String>opsForHash()).thenReturn(hashes);
        when(lists.range("validator:rules", 0, -1)).thenReturn(List.of("amount", "currency"));
        when(hashes.entries("validator:params:amount")).thenReturn(Map.of("min", "1"));
        when(hashes.entries("validator:params:currency")).thenReturn(Map.of());

        new ValidatorCacheRedis(repository, template).init();

        verify(repository).findActiveRulesWithParams("currency");
        org.mockito.Mockito.verifyNoMoreInteractions(repository);
    }
}
