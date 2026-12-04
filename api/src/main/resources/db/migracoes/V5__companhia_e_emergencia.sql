-- =====================================================================
-- VIVA+ | V5 — Modo Companhia e Emergência
--
-- Esta é a área sensível do produto: localização em tempo real e
-- acionamento de familiares. O documento do projeto deixa a decisão de
-- privacidade em aberto; o banco adota aqui a postura mais protetiva, e a
-- deixa explícita em regra, não em comentário:
--
--   1. trajeto só começa com consentimento de LOCALIZAÇÃO em vigor;
--   2. ponto de trajeto só é aceito enquanto o trajeto está em andamento;
--   3. pontos têm prazo de descarte — localização não é histórico eterno;
--   4. começo, fim e acionamentos ficam registrados em trilha própria.
-- =====================================================================

SET search_path TO vivamais, public;

-- ------------------------------------------------------------------
-- Trajeto acompanhado
-- ------------------------------------------------------------------

CREATE TABLE trajeto (
    id                uuid             PRIMARY KEY DEFAULT gen_random_uuid(),
    conta_id          uuid             NOT NULL REFERENCES conta(id) ON DELETE CASCADE,
    contato_id        uuid             REFERENCES contato_confianca(id) ON DELETE SET NULL,
    destino           rotulo           NOT NULL,
    previsao_minutos  smallint,
    iniciado_em       timestamptz      NOT NULL DEFAULT now(),
    encerrado_em      timestamptz,
    situacao          situacao_trajeto NOT NULL DEFAULT 'EM_ANDAMENTO',

    CONSTRAINT previsao_valida
        CHECK (previsao_minutos IS NULL OR previsao_minutos BETWEEN 1 AND 480),
    CONSTRAINT encerramento_coerente
        CHECK ((situacao = 'EM_ANDAMENTO') = (encerrado_em IS NULL)),
    CONSTRAINT encerramento_posterior
        CHECK (encerrado_em IS NULL OR encerrado_em >= iniciado_em)
);

COMMENT ON TABLE  trajeto IS 'Uma saída acompanhada pelo Modo Companhia, iniciada e encerrada pelo próprio titular.';
COMMENT ON COLUMN trajeto.contato_id IS 'Quem acompanha esta saída. Nulo quando o contato é removido depois.';
COMMENT ON COLUMN trajeto.previsao_minutos IS 'Quanto o titular espera demorar. Serve para avisar o contato se passar muito do previsto.';

-- Só pode haver um trajeto em andamento por titular.
CREATE UNIQUE INDEX trajeto_unico_em_andamento
    ON trajeto (conta_id)
    WHERE situacao = 'EM_ANDAMENTO';

CREATE INDEX trajeto_por_conta ON trajeto (conta_id, iniciado_em DESC);

-- ------------------------------------------------------------------
-- Pontos de localização
-- ------------------------------------------------------------------

CREATE TABLE ponto_trajeto (
    id              bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    trajeto_id      uuid        NOT NULL REFERENCES trajeto(id) ON DELETE CASCADE,
    latitude        latitude    NOT NULL,
    longitude       longitude   NOT NULL,
    precisao_metros numeric(6,1),
    registrado_em   timestamptz NOT NULL DEFAULT now(),

    CONSTRAINT precisao_valida
        CHECK (precisao_metros IS NULL OR precisao_metros >= 0)
);

COMMENT ON TABLE ponto_trajeto IS
    'Posições coletadas durante um trajeto. Chave sequencial (e não UUID): é a tabela que mais cresce, e aqui o volume pesa mais que a opacidade do identificador.';

CREATE INDEX ponto_por_trajeto ON ponto_trajeto (trajeto_id, registrado_em);
CREATE INDEX ponto_por_data    ON ponto_trajeto (registrado_em);

-- ------------------------------------------------------------------
-- Regra 1 — trajeto exige consentimento vigente
-- ------------------------------------------------------------------

CREATE OR REPLACE FUNCTION exigir_consentimento_localizacao()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = vivamais, pg_temp
AS $$
BEGIN
    IF NOT vivamais.consentimento_vigente(NEW.conta_id, 'LOCALIZACAO') THEN
        RAISE EXCEPTION
            'Sem consentimento vigente de LOCALIZACAO para a conta %', NEW.conta_id
            USING ERRCODE = 'check_violation',
                  HINT = 'Registre o consentimento antes de iniciar o Modo Companhia.';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER trajeto_exige_consentimento
    BEFORE INSERT ON trajeto
    FOR EACH ROW EXECUTE FUNCTION exigir_consentimento_localizacao();

-- ------------------------------------------------------------------
-- Regra 2 — ponto só entra em trajeto em andamento
--
-- Protege contra o erro mais provável do aplicativo: o aparelho continuar
-- enviando posição depois que o usuário encerrou o acompanhamento.
-- ------------------------------------------------------------------

CREATE OR REPLACE FUNCTION exigir_trajeto_em_andamento()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = vivamais, pg_temp
AS $$
DECLARE
    v_situacao situacao_trajeto;
BEGIN
    SELECT situacao INTO v_situacao
    FROM vivamais.trajeto WHERE id = NEW.trajeto_id;

    IF v_situacao IS DISTINCT FROM 'EM_ANDAMENTO' THEN
        RAISE EXCEPTION
            'Trajeto % não está em andamento (situação: %)', NEW.trajeto_id, v_situacao
            USING ERRCODE = 'check_violation',
                  HINT = 'O aplicativo deve parar de enviar posições ao encerrar o trajeto.';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER ponto_exige_trajeto_ativo
    BEFORE INSERT ON ponto_trajeto
    FOR EACH ROW EXECUTE FUNCTION exigir_trajeto_em_andamento();

-- ------------------------------------------------------------------
-- Regra 3 — descarte de localização (minimização, LGPD art. 6º, III)
-- ------------------------------------------------------------------

CREATE OR REPLACE FUNCTION descartar_pontos_antigos(p_dias integer DEFAULT 7)
RETURNS bigint
LANGUAGE plpgsql
SET search_path = vivamais, pg_temp
AS $$
DECLARE
    v_removidos bigint;
BEGIN
    DELETE FROM vivamais.ponto_trajeto
     WHERE registrado_em < now() - make_interval(days => p_dias);

    GET DIAGNOSTICS v_removidos = ROW_COUNT;
    RETURN v_removidos;
END;
$$;

COMMENT ON FUNCTION descartar_pontos_antigos(integer) IS
    'Apaga posições além do prazo de retenção. O trajeto (destino, início, fim) permanece; o rastro, não.';

-- ------------------------------------------------------------------
-- Emergência
-- ------------------------------------------------------------------

CREATE TABLE acionamento_emergencia (
    id          uuid             PRIMARY KEY DEFAULT gen_random_uuid(),
    conta_id    uuid             NOT NULL REFERENCES conta(id) ON DELETE CASCADE,
    contato_id  uuid             REFERENCES contato_confianca(id) ON DELETE SET NULL,
    trajeto_id  uuid             REFERENCES trajeto(id) ON DELETE SET NULL,
    tipo        tipo_acionamento NOT NULL,
    acionado_em timestamptz      NOT NULL DEFAULT now(),
    observacao  text
);

COMMENT ON TABLE acionamento_emergencia IS
    'Registro de cada uso do botão de emergência. Guardado inclusive quando o contato é removido depois, para não perder o histórico do episódio.';

CREATE INDEX acionamento_por_conta ON acionamento_emergencia (conta_id, acionado_em DESC);

-- ------------------------------------------------------------------
-- Regra 4 — trilha dos eventos sensíveis
--
-- Diferente de uma auditoria geral de todas as tabelas: aqui só entram os
-- fatos que envolvem localização, acionamento de terceiros e consentimento.
-- Guardar menos é, neste produto, guardar melhor.
-- ------------------------------------------------------------------

CREATE TABLE historico_evento (
    id           bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    conta_id     uuid,
    evento       rotulo      NOT NULL,
    referencia   uuid,
    detalhe      jsonb,
    ocorrido_em  timestamptz NOT NULL DEFAULT now()
);

COMMENT ON TABLE historico_evento IS
    'Trilha somente-inserção dos eventos sensíveis: trajetos, acionamentos de emergência e consentimentos.';

CREATE INDEX historico_por_conta ON historico_evento (conta_id, ocorrido_em DESC);
CREATE INDEX historico_por_evento ON historico_evento (evento, ocorrido_em DESC);

CREATE OR REPLACE FUNCTION registrar_evento()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = vivamais, pg_temp
AS $$
BEGIN
    IF TG_TABLE_NAME = 'trajeto' THEN
        IF TG_OP = 'INSERT' THEN
            INSERT INTO vivamais.historico_evento (conta_id, evento, referencia, detalhe)
            VALUES (NEW.conta_id, 'TRAJETO_INICIADO', NEW.id,
                    jsonb_build_object('destino', NEW.destino, 'contato_id', NEW.contato_id));
        ELSIF TG_OP = 'UPDATE' AND NEW.situacao IS DISTINCT FROM OLD.situacao THEN
            INSERT INTO vivamais.historico_evento (conta_id, evento, referencia, detalhe)
            VALUES (NEW.conta_id, 'TRAJETO_ENCERRADO', NEW.id,
                    jsonb_build_object('situacao', NEW.situacao));
        END IF;

    ELSIF TG_TABLE_NAME = 'acionamento_emergencia' THEN
        INSERT INTO vivamais.historico_evento (conta_id, evento, referencia, detalhe)
        VALUES (NEW.conta_id, 'EMERGENCIA_ACIONADA', NEW.id,
                jsonb_build_object('tipo', NEW.tipo, 'contato_id', NEW.contato_id));

    ELSIF TG_TABLE_NAME = 'consentimento' THEN
        INSERT INTO vivamais.historico_evento (conta_id, evento, referencia, detalhe)
        VALUES (NEW.conta_id,
                CASE WHEN NEW.revogado_em IS NULL THEN 'CONSENTIMENTO_CONCEDIDO'
                     ELSE 'CONSENTIMENTO_REVOGADO' END,
                NEW.id,
                jsonb_build_object('finalidade', NEW.finalidade, 'versao_termo', NEW.versao_termo));
    END IF;

    RETURN NULL;  -- gatilho AFTER: o valor de retorno é ignorado
END;
$$;

CREATE TRIGGER trajeto_registra_evento
    AFTER INSERT OR UPDATE ON trajeto
    FOR EACH ROW EXECUTE FUNCTION registrar_evento();

CREATE TRIGGER emergencia_registra_evento
    AFTER INSERT ON acionamento_emergencia
    FOR EACH ROW EXECUTE FUNCTION registrar_evento();

CREATE TRIGGER consentimento_registra_evento
    AFTER INSERT OR UPDATE ON consentimento
    FOR EACH ROW EXECUTE FUNCTION registrar_evento();
