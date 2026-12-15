-- V1 - cadastro de negocio do cliente.
-- Fontes: DECISOES.md, "CPF: blind index" e "Tabela customer: nulidade e email".
--
-- CPF nunca em claro:
--   document_hash      HMAC-SHA256 com pepper (blind index): sustenta UNIQUE e busca por igualdade
--   document_encrypted AES-GCM, reversivel: ler o CPF quando precisar
--   document_last_five ultimos 5 digitos, para a mascara ***.***.789-00 sem descriptografar
--
-- customer nao e registro financeiro: UPDATE e updated_at sao permitidos (a regra 7 vale
-- para ledger/transacao). O historico de contato vive em customer_contact_history.

CREATE TABLE customer (
    id                  UUID         NOT NULL,
    document_hash       BYTEA        NOT NULL,
    document_encrypted  BYTEA        NOT NULL,
    document_last_five  CHAR(5)      NOT NULL,
    full_name           VARCHAR(150) NOT NULL,
    birth_date          DATE         NOT NULL,
    email               VARCHAR(255) NOT NULL,
    phone               VARCHAR(20),
    status              VARCHAR(20)  NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT customer_pkey PRIMARY KEY (id),
    CONSTRAINT customer_document_hash_key UNIQUE (document_hash),
    -- HMAC-SHA256 tem sempre 32 bytes; outro tamanho e dado corrompido.
    CONSTRAINT customer_document_hash_length_check
        CHECK (octet_length(document_hash) = 32),
    -- Nome nao e normalizado, mas precisa de ao menos um caractere que nao seja
    -- whitespace (espaco, tab, quebra de linha). btrim so tiraria espaco.
    CONSTRAINT customer_full_name_not_blank_check
        CHECK (full_name ~ '\S'),
    -- O banco so aceita email ja normalizado: minusculo e sem nenhum whitespace (nas
    -- pontas ou no meio); quem normaliza e a aplicacao. Sem isto ' ana@x.com '
    -- conviveria com 'ana@x.com'.
    CONSTRAINT customer_email_normalized_check
        CHECK (email = lower(email) AND email !~ '\s'),
    -- CHAR(5) so limita o tamanho: sem este CHECK letras passariam e '789' viraria
    -- '789  '. A mascara ***.***.789-00 exige exatamente cinco digitos.
    CONSTRAINT customer_document_last_five_check
        CHECK (document_last_five ~ '^[0-9]{5}$'),
    -- Ciclo de vida explicito: PENDING_KYC existe porque o KYC roda como consumidor
    -- assincrono. O banco garante os valores, nao so a aplicacao.
    CONSTRAINT customer_status_check
        CHECK (status IN ('PENDING_KYC', 'APPROVED', 'REJECTED', 'SUSPENDED', 'CLOSED'))
);

-- Email unico sem diferenciar maiusculas. UNIQUE simples em email deixaria
-- 'Ana@x.com' e 'ana@x.com' coexistirem; por isso nao existe constraint UNIQUE em email,
-- so este indice de expressao. Com customer_email_normalized_check de pe ele equivale a
-- um UNIQUE simples, mas e ele que garante a regra se o CHECK for relaxado um dia.
CREATE UNIQUE INDEX customer_email_lower_key ON customer (lower(email));
