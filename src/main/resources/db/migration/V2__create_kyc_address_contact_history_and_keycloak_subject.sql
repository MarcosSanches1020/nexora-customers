-- V2 - tabelas de apoio do customers e o vinculo com o Keycloak.
-- Fontes: card "Criar migration V2 das tabelas kyc_analysis, customer_address e
-- customer_contact_history"; ARQUITETURA.md, secao 5; DECISOES.md, "Tipo de endereco",
-- "KYC automatico", "Autenticacao: Keycloak", "V1 saiu sem keycloak_subject - corrigido na
-- V2" e "customer_contact_history.changed_by".
--
-- FK para customer e permitida: mesmo banco, mesmo servico (a regra "sem FK" vale entre
-- servicos). Sem ON DELETE CASCADE de proposito: apagar o cliente nao pode levar junto o
-- motivo do KYC nem a trilha de troca de contato.

-- Toda FK ganha indice em customer_id: o Postgres nao indexa FK sozinho, e sem o indice
-- cada busca por cliente e cada DELETE/UPDATE em customer varreria a tabela filha.

-- ---------------------------------------------------------------- append-only

-- Trilha de auditoria que alguem pode editar nao e trilha. Mesmo mecanismo decidido para o
-- ledger_entry do accounts: o banco recusa, nao a convencao. SQLSTATE 23001
-- (restrict_violation) e nome da tabela na mensagem deixam o erro inconfundivel: nenhuma
-- FK do servico e ON DELETE RESTRICT, entao este codigo so nasce aqui.
CREATE FUNCTION reject_append_only_change() RETURNS trigger
    LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION '% is append-only: % is not allowed', TG_TABLE_NAME, TG_OP
        USING ERRCODE = 'restrict_violation';
END;
$$;

-- ---------------------------------------------------------------- customer.keycloak_subject

-- A V1 saiu sem esta coluna e migration aplicada nao se reescreve. Nullable: o cadastro
-- nasce antes do usuario no Keycloak, que so e criado depois do KYC aprovado. UNIQUE
-- aceita varios NULL no Postgres.
ALTER TABLE customer ADD COLUMN keycloak_subject UUID;
ALTER TABLE customer ADD CONSTRAINT customer_keycloak_subject_key UNIQUE (keycloak_subject);

-- ---------------------------------------------------------------- kyc_analysis

-- customer.status diz o que o cliente e hoje; esta tabela diz por que, e sob qual versao
-- da regra (rules_applied). Decisao auditavel: sem motivo ou sem regra ela nao explica nada.
CREATE TABLE kyc_analysis (
    id             UUID         NOT NULL,
    customer_id    UUID         NOT NULL,
    result         VARCHAR(20)  NOT NULL,
    reason         VARCHAR(200) NOT NULL,
    rules_applied  JSONB        NOT NULL,
    analyzed_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT kyc_analysis_pkey PRIMARY KEY (id),
    CONSTRAINT kyc_analysis_customer_id_fkey
        FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT kyc_analysis_result_check
        CHECK (result IN ('APPROVED', 'REJECTED')),
    CONSTRAINT kyc_analysis_reason_not_blank_check
        CHECK (reason ~ '\S')
);

CREATE INDEX kyc_analysis_customer_id_idx ON kyc_analysis (customer_id);

CREATE TRIGGER kyc_analysis_append_only_trg
    BEFORE UPDATE OR DELETE ON kyc_analysis
    FOR EACH ROW EXECUTE FUNCTION reject_append_only_change();

-- ---------------------------------------------------------------- customer_address

CREATE TABLE customer_address (
    id            UUID         NOT NULL,
    customer_id   UUID         NOT NULL,
    zip_code      VARCHAR(8)   NOT NULL,
    address_type  VARCHAR(20)  NOT NULL,
    street        VARCHAR(150) NOT NULL,
    -- Texto, nao inteiro: existe "s/n" e "km 42".
    number        VARCHAR(20)  NOT NULL,
    complement    VARCHAR(100),
    district      VARCHAR(100) NOT NULL,
    city          VARCHAR(100) NOT NULL,
    state         CHAR(2)      NOT NULL,
    country       CHAR(2)      NOT NULL DEFAULT 'BR',
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),

    CONSTRAINT customer_address_pkey PRIMARY KEY (id),
    CONSTRAINT customer_address_customer_id_fkey
        FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT customer_address_address_type_check
        CHECK (address_type IN ('RESIDENTIAL', 'BILLING', 'COMMERCIAL')),
    -- CEP so com digitos: a mascara 01310-100 e da tela, quem tira o hifen e a aplicacao.
    CONSTRAINT customer_address_zip_code_check
        CHECK (zip_code ~ '^[0-9]{8}$'),
    -- CHAR(2) so limita o tamanho: sem estes CHECKs 'sp' passaria e 'S' viraria 'S '.
    CONSTRAINT customer_address_state_check
        CHECK (state ~ '^[A-Z]{2}$'),
    CONSTRAINT customer_address_country_check
        CHECK (country ~ '^[A-Z]{2}$'),
    -- Obrigatorio e nao pode ser so whitespace: um NOT NULL que aceita ' ' nao garante nada.
    CONSTRAINT customer_address_street_not_blank_check
        CHECK (street ~ '\S'),
    CONSTRAINT customer_address_number_not_blank_check
        CHECK (number ~ '\S'),
    CONSTRAINT customer_address_district_not_blank_check
        CHECK (district ~ '\S'),
    CONSTRAINT customer_address_city_not_blank_check
        CHECK (city ~ '\S')
);

-- No maximo um residencial por cliente, garantido pelo Postgres e nao por um if no service
-- que alguem esquece de chamar. Parcial: os outros tipos podem se repetir.
CREATE UNIQUE INDEX customer_one_residential_idx
    ON customer_address (customer_id) WHERE address_type = 'RESIDENTIAL';

-- O indice parcial acima so cobre RESIDENTIAL; a busca por todos os enderecos precisa deste.
CREATE INDEX customer_address_customer_id_idx ON customer_address (customer_id);

-- ---------------------------------------------------------------- customer_contact_history

-- Troca de email e vetor de fraude (invade, troca o email, recupera a senha). Sem rastro de
-- valor anterior, autor, momento e IP nao ha investigacao.
CREATE TABLE customer_contact_history (
    id           UUID         NOT NULL,
    customer_id  UUID         NOT NULL,
    field        VARCHAR(20)  NOT NULL,
    -- Mesmo tamanho de customer.email, o maior dos dois campos rastreados. old_value e
    -- NULL no primeiro registro do campo.
    old_value    VARCHAR(255),
    new_value    VARCHAR(255) NOT NULL,
    changed_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    -- sub do JWT do Keycloak, nunca o que o front mandar. Sem FK: quem troca pode ser um
    -- gerente, nao o proprio cliente.
    changed_by   UUID         NOT NULL,
    source_ip    INET         NOT NULL,

    CONSTRAINT customer_contact_history_pkey PRIMARY KEY (id),
    CONSTRAINT customer_contact_history_customer_id_fkey
        FOREIGN KEY (customer_id) REFERENCES customer (id),
    CONSTRAINT customer_contact_history_field_check
        CHECK (field IN ('EMAIL', 'PHONE'))
);

CREATE INDEX customer_contact_history_customer_id_idx ON customer_contact_history (customer_id);

CREATE TRIGGER customer_contact_history_append_only_trg
    BEFORE UPDATE OR DELETE ON customer_contact_history
    FOR EACH ROW EXECUTE FUNCTION reject_append_only_change();
