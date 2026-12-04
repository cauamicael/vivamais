-- =====================================================================
-- VIVA+ | V2 — Pessoas: conta, acessibilidade, rede de confiança e
--                       consentimento
--
-- Organização por área do produto: cada migração traz as suas tabelas já
-- com índices, gatilhos e regras. Não há uma migração "de índices" e outra
-- "de gatilhos" — quem for ler a área de pessoas encontra tudo num arquivo.
-- =====================================================================

SET search_path TO vivamais, public;

-- ------------------------------------------------------------------
-- Conta: o titular do VIVA+ (a pessoa 60+)
-- ------------------------------------------------------------------

CREATE TABLE conta (
    id            uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    nome          rotulo      NOT NULL,
    email         endereco_email NOT NULL,
    senha_hash    text        NOT NULL,
    telefone      telefone_br,
    nascimento    date,
    ativa         boolean     NOT NULL DEFAULT true,
    registrado_em timestamptz NOT NULL DEFAULT now(),
    alterado_em   timestamptz NOT NULL DEFAULT now(),

    CONSTRAINT conta_nascimento_passado
        CHECK (nascimento IS NULL OR nascimento < current_date)
);

COMMENT ON TABLE  conta IS 'Titular do VIVA+. O produto é de uso individual: quem usa o app é a própria pessoa 60+.';
COMMENT ON COLUMN conta.senha_hash IS 'Hash gerado pela aplicação (bcrypt). A senha em claro nunca chega ao banco.';

-- Login não diferencia maiúsculas de minúsculas.
CREATE UNIQUE INDEX conta_email_unico ON conta (lower(email));

CREATE TRIGGER conta_marca_alteracao
    BEFORE UPDATE ON conta
    FOR EACH ROW EXECUTE FUNCTION marcar_alteracao();

-- ------------------------------------------------------------------
-- Preferências de acessibilidade
--
-- Tabela separada, e não colunas na conta, por dois motivos: são lidas a
-- cada abertura do app (registro pequeno, cache fácil) e crescem conforme
-- o produto ganha recursos de acessibilidade.
-- ------------------------------------------------------------------

CREATE TABLE preferencia_acessibilidade (
    conta_id        uuid         PRIMARY KEY REFERENCES conta(id) ON DELETE CASCADE,
    escala_texto    numeric(2,1) NOT NULL DEFAULT 1.0,
    alto_contraste  boolean      NOT NULL DEFAULT false,
    leitura_em_voz  boolean      NOT NULL DEFAULT false,
    aviso_sonoro    boolean      NOT NULL DEFAULT true,
    aviso_vibracao  boolean      NOT NULL DEFAULT true,
    alterado_em     timestamptz  NOT NULL DEFAULT now(),

    CONSTRAINT escala_texto_suportada
        CHECK (escala_texto IN (1.0, 1.2, 1.5, 1.8, 2.0))
);

COMMENT ON COLUMN preferencia_acessibilidade.escala_texto IS
    'Multiplicador do tamanho da fonte. Valores fechados: a interface é desenhada e testada em cada um deles.';

CREATE TRIGGER preferencia_marca_alteracao
    BEFORE UPDATE ON preferencia_acessibilidade
    FOR EACH ROW EXECUTE FUNCTION marcar_alteracao();

-- ------------------------------------------------------------------
-- Rede de confiança: quem o titular aciona e quem pode acompanhá-lo
-- ------------------------------------------------------------------

CREATE TABLE contato_confianca (
    id                uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    conta_id          uuid        NOT NULL REFERENCES conta(id) ON DELETE CASCADE,
    nome              rotulo      NOT NULL,
    telefone          telefone_br NOT NULL,
    parentesco        rotulo,
    ordem             smallint    NOT NULL DEFAULT 1,
    recebe_emergencia boolean     NOT NULL DEFAULT true,
    acompanha_trajeto boolean     NOT NULL DEFAULT false,
    registrado_em     timestamptz NOT NULL DEFAULT now(),
    alterado_em       timestamptz NOT NULL DEFAULT now(),

    CONSTRAINT ordem_valida CHECK (ordem BETWEEN 1 AND 9),
    CONSTRAINT telefone_unico_por_conta UNIQUE (conta_id, telefone),
    -- A ordem de acionamento precisa ser inequívoca: na emergência não há
    -- tempo para o aplicativo "escolher" entre dois contatos empatados.
    CONSTRAINT ordem_unica_por_conta UNIQUE (conta_id, ordem)
);

COMMENT ON COLUMN contato_confianca.ordem IS 'Sequência de acionamento na emergência: 1 é o primeiro a ser chamado.';
COMMENT ON COLUMN contato_confianca.acompanha_trajeto IS 'Pode receber a localização durante o Modo Companhia.';

CREATE INDEX contato_por_conta ON contato_confianca (conta_id, ordem);

CREATE TRIGGER contato_marca_alteracao
    BEFORE UPDATE ON contato_confianca
    FOR EACH ROW EXECUTE FUNCTION marcar_alteracao();

-- ------------------------------------------------------------------
-- Consentimento (LGPD) — por finalidade, revogável
--
-- O VIVA+ trata localização e contatos de familiares. Um "aceito os termos"
-- único não serve: cada finalidade é consentida e revogada em separado, e a
-- revogação não apaga o histórico, apenas o encerra.
-- ------------------------------------------------------------------

CREATE TABLE consentimento (
    id            uuid             PRIMARY KEY DEFAULT gen_random_uuid(),
    conta_id      uuid             NOT NULL REFERENCES conta(id) ON DELETE CASCADE,
    finalidade    finalidade_dado  NOT NULL,
    versao_termo  rotulo           NOT NULL,
    concedido_em  timestamptz      NOT NULL DEFAULT now(),
    revogado_em   timestamptz,

    CONSTRAINT revogacao_posterior
        CHECK (revogado_em IS NULL OR revogado_em >= concedido_em)
);

COMMENT ON TABLE consentimento IS
    'Consentimento por finalidade (LGPD, art. 8º e 9º). A revogação encerra o registro; não o apaga.';

-- No máximo um consentimento VIGENTE por finalidade. Os revogados ficam
-- guardados como histórico, e o índice parcial os ignora.
CREATE UNIQUE INDEX consentimento_vigente_unico
    ON consentimento (conta_id, finalidade)
    WHERE revogado_em IS NULL;

-- ------------------------------------------------------------------
-- Pergunta que o resto do banco faz o tempo todo
-- ------------------------------------------------------------------

CREATE OR REPLACE FUNCTION consentimento_vigente(p_conta uuid, p_finalidade finalidade_dado)
RETURNS boolean
LANGUAGE sql
STABLE
SET search_path = vivamais, pg_temp
AS $$
    SELECT EXISTS (
        SELECT 1 FROM vivamais.consentimento c
        WHERE c.conta_id = p_conta
          AND c.finalidade = p_finalidade
          AND c.revogado_em IS NULL
    );
$$;

COMMENT ON FUNCTION consentimento_vigente(uuid, finalidade_dado) IS
    'Verdadeiro quando há consentimento em vigor para a finalidade. Usada pelos gatilhos do Modo Companhia.';
