-- Keep duplicate checking active when rerunning the seed on an existing database.
INSERT INTO validations.validation_rules
    (validator_name, is_active, priority)
VALUES
    ('DUPLICATION_TXN_RULE', TRUE, 0)
ON DUPLICATE KEY UPDATE is_active = TRUE, priority = 0;

UPDATE validations.validation_rules
SET is_active = FALSE
WHERE validator_name = 'PAYMENT_ATTEMPT_THRESHOLD_RULE';
