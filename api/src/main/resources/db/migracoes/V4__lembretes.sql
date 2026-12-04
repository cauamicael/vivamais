-- =====================================================================
-- VIVA+ | V4 — Lembretes
--
-- O lembrete é a regra ("me avise 30 minutos antes da consulta", "me avise
-- a cada dose"). A ocorrência é cada aviso concreto, com o seu desfecho.
--
-- Separar os dois é o que permite responder à pergunta que importa para a
-- família: não "quantos lembretes existem", mas "quantos avisos foram dados
-- e quantos ficaram sem resposta".
-- =====================================================================

SET search_path TO vivamais, public;

CREATE TABLE lembrete (
    id                   uuid            PRIMARY KEY DEFAULT gen_random_uuid(),
    conta_id             uuid            NOT NULL REFERENCES conta(id) ON DELETE CASCADE,
    origem               origem_lembrete NOT NULL,
    compromisso_id       uuid            REFERENCES compromisso(id) ON DELETE CASCADE,
    posologia_id         uuid            REFERENCES posologia(id)   ON DELETE CASCADE,
    antecedencia_minutos smallint        NOT NULL DEFAULT 0,
    repetir_apos_minutos smallint,
    ativo                boolean         NOT NULL DEFAULT true,
    registrado_em        timestamptz     NOT NULL DEFAULT now(),

    -- Exatamente um vínculo, e ele tem que combinar com a origem declarada.
    CONSTRAINT vinculo_unico
        CHECK (num_nonnulls(compromisso_id, posologia_id) = 1),
    CONSTRAINT origem_combina_com_vinculo
        CHECK (
            (origem = 'COMPROMISSO' AND compromisso_id IS NOT NULL) OR
            (origem = 'MEDICAMENTO' AND posologia_id   IS NOT NULL)
        ),

    CONSTRAINT antecedencia_valida
        CHECK (antecedencia_minutos BETWEEN 0 AND 1440),
    CONSTRAINT repeticao_valida
        CHECK (repetir_apos_minutos IS NULL OR repetir_apos_minutos BETWEEN 5 AND 120)
);

COMMENT ON COLUMN lembrete.antecedencia_minutos IS
    'Quanto antes do horário o aviso é dado. Zero para remédio; algo como 60 para uma consulta.';
COMMENT ON COLUMN lembrete.repetir_apos_minutos IS
    'Se ninguém confirmar, reavisa depois desse intervalo. Nulo = não insiste.';

CREATE INDEX lembrete_por_conta ON lembrete (conta_id) WHERE ativo;
CREATE INDEX lembrete_por_compromisso ON lembrete (compromisso_id);
CREATE INDEX lembrete_por_posologia   ON lembrete (posologia_id);

-- ------------------------------------------------------------------
-- Ocorrência: um aviso concreto
-- ------------------------------------------------------------------

CREATE TABLE ocorrencia_lembrete (
    id            uuid                PRIMARY KEY DEFAULT gen_random_uuid(),
    lembrete_id   uuid                NOT NULL REFERENCES lembrete(id) ON DELETE CASCADE,
    momento       timestamptz         NOT NULL,
    situacao      situacao_ocorrencia NOT NULL DEFAULT 'AGENDADA',
    avisado_em    timestamptz,
    respondido_em timestamptz,
    registrado_em timestamptz         NOT NULL DEFAULT now(),

    -- Nunca dois avisos do mesmo lembrete no mesmo instante. É esta regra
    -- que torna seguro reprocessar a geração de ocorrências.
    CONSTRAINT ocorrencia_sem_duplicata UNIQUE (lembrete_id, momento),

    CONSTRAINT resposta_exige_aviso
        CHECK (respondido_em IS NULL OR avisado_em IS NOT NULL),
    CONSTRAINT desfecho_coerente
        CHECK (
            (situacao IN ('CONFIRMADA', 'DISPENSADA') AND respondido_em IS NOT NULL) OR
            (situacao NOT IN ('CONFIRMADA', 'DISPENSADA') AND respondido_em IS NULL)
        )
);

COMMENT ON TABLE ocorrencia_lembrete IS
    'Cada aviso previsto e o que aconteceu com ele. Base dos relatórios de rotina.';
COMMENT ON COLUMN ocorrencia_lembrete.situacao IS
    'AGENDADA → AVISADA → CONFIRMADA | DISPENSADA | NAO_CONFIRMADA (quando o prazo passou sem resposta).';

-- Fila de disparo: o que está agendado e já venceu.
CREATE INDEX ocorrencia_a_disparar
    ON ocorrencia_lembrete (momento)
    WHERE situacao = 'AGENDADA';

CREATE INDEX ocorrencia_por_lembrete
    ON ocorrencia_lembrete (lembrete_id, momento DESC);

-- O carimbo de resposta segue a situação, como na agenda.
CREATE OR REPLACE FUNCTION ajustar_resposta_ocorrencia()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = vivamais, pg_temp
AS $$
BEGIN
    IF NEW.situacao IN ('CONFIRMADA', 'DISPENSADA') THEN
        IF NEW.avisado_em IS NULL THEN
            NEW.avisado_em := now();
        END IF;
        IF NEW.respondido_em IS NULL THEN
            NEW.respondido_em := now();
        END IF;
    ELSE
        NEW.respondido_em := NULL;
        IF NEW.situacao = 'AVISADA' AND NEW.avisado_em IS NULL THEN
            NEW.avisado_em := now();
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER ocorrencia_ajusta_resposta
    BEFORE INSERT OR UPDATE ON ocorrencia_lembrete
    FOR EACH ROW EXECUTE FUNCTION ajustar_resposta_ocorrencia();

-- ------------------------------------------------------------------
-- Geração das ocorrências do dia para uma posologia
--
-- Roda uma vez por dia (ou sob demanda). É idempotente: se já existir
-- ocorrência para aquele instante, ela é ignorada em vez de duplicar.
-- ------------------------------------------------------------------

CREATE OR REPLACE FUNCTION gerar_ocorrencias_do_dia(p_conta uuid, p_dia date)
RETURNS integer
LANGUAGE plpgsql
SET search_path = vivamais, pg_temp
AS $$
DECLARE
    v_criadas integer := 0;
BEGIN
    WITH doses AS (
        SELECT l.id AS lembrete_id,
               (p_dia + p.primeira_dose)::timestamptz
                   + make_interval(hours => (g.n * p.intervalo_horas)) AS momento
        FROM       vivamais.lembrete    l
        JOIN       vivamais.posologia   p ON p.id = l.posologia_id
        JOIN       vivamais.medicamento m ON m.id = p.medicamento_id
        CROSS JOIN LATERAL generate_series(0, (24 / p.intervalo_horas) - 1) AS g(n)
        WHERE l.conta_id = p_conta
          AND l.ativo
          AND l.origem = 'MEDICAMENTO'
          AND p.ativa
          AND m.ativo
          AND p.inicio <= p_dia
          AND (p.fim IS NULL OR p.fim >= p_dia)
    )
    INSERT INTO vivamais.ocorrencia_lembrete (lembrete_id, momento)
    SELECT lembrete_id, momento FROM doses
    ON CONFLICT ON CONSTRAINT ocorrencia_sem_duplicata DO NOTHING;

    GET DIAGNOSTICS v_criadas = ROW_COUNT;
    RETURN v_criadas;
END;
$$;

COMMENT ON FUNCTION gerar_ocorrencias_do_dia(uuid, date) IS
    'Cria os avisos de medicamento do dia a partir das posologias ativas. Pode ser executada mais de uma vez com segurança.';

-- ------------------------------------------------------------------
-- Fechamento do dia: o que venceu sem resposta vira NAO_CONFIRMADA
-- ------------------------------------------------------------------

CREATE OR REPLACE FUNCTION encerrar_ocorrencias_vencidas(p_tolerancia_minutos integer DEFAULT 90)
RETURNS integer
LANGUAGE plpgsql
SET search_path = vivamais, pg_temp
AS $$
DECLARE
    v_afetadas integer;
BEGIN
    UPDATE vivamais.ocorrencia_lembrete
       SET situacao = 'NAO_CONFIRMADA'
     WHERE situacao IN ('AGENDADA', 'AVISADA')
       AND momento < now() - make_interval(mins => p_tolerancia_minutos);

    GET DIAGNOSTICS v_afetadas = ROW_COUNT;
    RETURN v_afetadas;
END;
$$;

COMMENT ON FUNCTION encerrar_ocorrencias_vencidas(integer) IS
    'Fecha avisos vencidos sem resposta. A tolerância evita marcar como falha um remédio tomado com atraso.';
