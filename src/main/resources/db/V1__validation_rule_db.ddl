CREATE DATABASE IF NOT EXISTS validations;
USE validations;

CREATE TABLE IF NOT EXISTS merchant_payment_request (
    id BIGINT NOT NULL AUTO_INCREMENT,
    end_user_id VARCHAR(255) NULL,
    merchant_txn_ref VARCHAR(255) NOT NULL,
    reference_at DATETIME(6) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_merchant_payment_request_txn_ref UNIQUE (merchant_txn_ref),
    INDEX idx_merchant_payment_request_end_user_id (end_user_id)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS validator_rule_param (
    id BIGINT NOT NULL AUTO_INCREMENT,
    param_name VARCHAR(100) NOT NULL,
    param_value VARCHAR(255) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id)
) ENGINE = InnoDB;

CREATE TABLE IF NOT EXISTS validator_rule (
    id BIGINT NOT NULL AUTO_INCREMENT,
    validator_name VARCHAR(255) NULL,
    is_active BOOLEAN NOT NULL,
    params_id BIGINT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    CONSTRAINT uk_validator_rule_params UNIQUE (params_id),
    CONSTRAINT fk_validator_rule_params FOREIGN KEY (params_id)
        REFERENCES validator_rule_param (id)
) ENGINE = InnoDB;
