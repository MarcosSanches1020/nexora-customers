-- V4 - renda mensal (DECISOES.md, "Cheque especial: limite = 1x a renda" e "Renda: CHECK e migration").
-- Sem default nem backfill em monthly_income_cents: com cliente existente a migration falha, e deve.

ALTER TABLE customer
    ADD COLUMN monthly_income_cents    BIGINT  NOT NULL,
    ADD COLUMN monthly_income_currency CHAR(3) NOT NULL DEFAULT 'BRL',
    ADD CONSTRAINT customer_monthly_income_cents_check
        CHECK (monthly_income_cents >= 0),
    ADD CONSTRAINT customer_monthly_income_currency_check
        CHECK (monthly_income_currency ~ '^[A-Z]{3}$');
