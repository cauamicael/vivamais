-- =====================================================================
-- VIVA+ | V3 — Agenda e medicamentos
--
-- Duas coisas diferentes, que a interface mostra lado a lado:
--   • compromisso — acontece uma vez, numa data e hora (consulta, exame,
--     caminhada, visita);
--   • medicamento + posologia — se repete indefinidamente, de X em X horas.
--
-- Por isso não há uma tabela só de "eventos": a repetição do remédio é
-- regra, a do compromisso é exceção.
-- =====================================================================

SET search_path TO vivamais, public;

-- ------------------------------------------------------------------
-- Agenda
-- ------------------------------------------------------------------

CREATE TABLE compromisso (
    id              uuid                  PRIMARY KEY DEFAULT gen_random_uuid(),
    conta_id        uuid                  NOT NULL REFERENCES conta(id) ON DELETE CASCADE,
    titulo          rotulo                NOT NULL,
    categoria       categoria_compromisso NOT NULL DEFAULT 'TAREFA',
    local           rotulo,
    observacao      text,
    inicio          timestamptz           NOT NULL,
    duracao_minutos integer,
    situacao        situacao_compromisso  NOT NULL DEFAULT 'AGENDADO',
    concluido_em    timestamptz,
    registrado_em   timestamptz           NOT NULL DEFAULT now(),
    alterado_em     timestamptz           NOT NULL DEFAULT now(),

    CONSTRAINT duracao_positiva
        CHECK (duracao_minutos IS NULL OR duracao_minutos BETWEEN 1 AND 1440),

    -- 'concluido_em' existe se, e somente se, o compromisso está concluído.
    CONSTRAINT conclusao_coerente
        CHECK ((situacao = 'CONCLUIDO') = (concluido_em IS NOT NULL))
);

COMMENT ON TABLE  compromisso IS 'Item da agenda do titular: consulta, exame, atividade, tarefa ou compromisso social.';
COMMENT ON COLUMN compromisso.local IS 'Onde acontece. Entra no cartão da agenda e na mensagem do lembrete.';

-- A consulta mais frequente do app é "o que eu tenho hoje", seguida de
-- "o que vem pela frente". Ambas são varreduras por conta e por início.
CREATE INDEX compromisso_por_conta_inicio
    ON compromisso (conta_id, inicio);

-- Fila do que ainda está de pé — alimenta a tela inicial.
CREATE INDEX compromisso_agendado
    ON compromisso (conta_id, inicio)
    WHERE situacao = 'AGENDADO';

CREATE TRIGGER compromisso_marca_alteracao
    BEFORE UPDATE ON compromisso
    FOR EACH ROW EXECUTE FUNCTION marcar_alteracao();

-- O carimbo de conclusão é responsabilidade do banco: a aplicação só muda
-- a situação, e a regra acima nunca pode ser violada por descuido.
CREATE OR REPLACE FUNCTION ajustar_conclusao_compromisso()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = vivamais, pg_temp
AS $$
BEGIN
    IF NEW.situacao = 'CONCLUIDO' AND NEW.concluido_em IS NULL THEN
        NEW.concluido_em := now();
    ELSIF NEW.situacao <> 'CONCLUIDO' THEN
        NEW.concluido_em := NULL;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER compromisso_ajusta_conclusao
    BEFORE INSERT OR UPDATE ON compromisso
    FOR EACH ROW EXECUTE FUNCTION ajustar_conclusao_compromisso();

-- ------------------------------------------------------------------
-- Medicamentos
-- ------------------------------------------------------------------

CREATE TABLE medicamento (
    id             uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    conta_id       uuid        NOT NULL REFERENCES conta(id) ON DELETE CASCADE,
    nome           rotulo      NOT NULL,
    dose           rotulo,
    instrucao      text,
    estoque_atual  integer,
    estoque_alerta integer,
    ativo          boolean     NOT NULL DEFAULT true,
    registrado_em  timestamptz NOT NULL DEFAULT now(),
    alterado_em    timestamptz NOT NULL DEFAULT now(),

    CONSTRAINT estoque_nao_negativo
        CHECK (estoque_atual IS NULL OR estoque_atual >= 0),
    CONSTRAINT estoque_alerta_valido
        CHECK (estoque_alerta IS NULL OR estoque_alerta >= 0)
);

COMMENT ON COLUMN medicamento.estoque_atual IS
    'Quantidade em casa. Opcional: serve para avisar antes de acabar, problema real de quem usa remédio contínuo.';
COMMENT ON COLUMN medicamento.estoque_alerta IS
    'Quando o estoque chega a esse número, o app avisa que é hora de comprar.';

CREATE INDEX medicamento_ativo_por_conta
    ON medicamento (conta_id, nome)
    WHERE ativo;

CREATE TRIGGER medicamento_marca_alteracao
    BEFORE UPDATE ON medicamento
    FOR EACH ROW EXECUTE FUNCTION marcar_alteracao();

-- ------------------------------------------------------------------
-- Posologia: a repetição, por intervalo
--
-- "De 8 em 8 horas a partir das 06:00" é como a receita é escrita e como o
-- usuário fala. Guardar o intervalo (e não uma lista de horários) mantém o
-- dado fiel à receita e deixa o cálculo dos horários para quem gera as
-- ocorrências do lembrete.
-- ------------------------------------------------------------------

CREATE TABLE posologia (
    id              uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    medicamento_id  uuid        NOT NULL REFERENCES medicamento(id) ON DELETE CASCADE,
    intervalo_horas smallint    NOT NULL,
    primeira_dose   time        NOT NULL,
    inicio          date        NOT NULL DEFAULT current_date,
    fim             date,
    ativa           boolean     NOT NULL DEFAULT true,
    registrado_em   timestamptz NOT NULL DEFAULT now(),

    CONSTRAINT intervalo_divide_o_dia
        CHECK (intervalo_horas IN (4, 6, 8, 12, 24)),
    CONSTRAINT periodo_coerente
        CHECK (fim IS NULL OR fim >= inicio)
);

COMMENT ON TABLE  posologia IS 'Como o medicamento é tomado: intervalo entre doses e horário da primeira do dia.';
COMMENT ON CONSTRAINT intervalo_divide_o_dia ON posologia IS
    'Intervalos que fecham em 24 horas. Impede horários que "andam" de dia para dia e confundem o usuário.';

CREATE INDEX posologia_ativa
    ON posologia (medicamento_id)
    WHERE ativa;

-- Quantas doses por dia esta posologia gera.
CREATE OR REPLACE FUNCTION doses_por_dia(p_posologia uuid)
RETURNS smallint
LANGUAGE sql
STABLE
SET search_path = vivamais, pg_temp
AS $$
    SELECT (24 / p.intervalo_horas)::smallint
    FROM vivamais.posologia p
    WHERE p.id = p_posologia;
$$;
