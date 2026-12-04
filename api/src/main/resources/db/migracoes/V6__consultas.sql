-- =====================================================================
-- VIVA+ | V6 — Consultas publicadas (views)
--
-- Cada view existe para uma tela. O nome diz a tela, e não a tabela: é o
-- contrato que o back-end consome, e o que permite reorganizar as tabelas
-- adiante sem reescrever a aplicação.
-- =====================================================================

SET search_path TO vivamais, public;

-- ------------------------------------------------------------------
-- Tela Agenda — o dia de hoje
-- ------------------------------------------------------------------

CREATE OR REPLACE VIEW tela_agenda_hoje AS
SELECT c.id,
       c.conta_id,
       c.titulo,
       c.categoria,
       c.local,
       c.inicio,
       c.inicio::time AS horario,
       c.duracao_minutos,
       c.situacao,
       c.concluido_em
FROM   vivamais.compromisso c
WHERE  c.inicio::date = current_date
  AND  c.situacao <> 'CANCELADO'
ORDER  BY c.inicio;

COMMENT ON VIEW tela_agenda_hoje IS 'Compromissos de hoje, em ordem de horário, sem os cancelados.';

-- ------------------------------------------------------------------
-- Tela Início — o que vem a seguir (próximas 24 horas)
--
-- Junta as duas naturezas de aviso numa lista só, porque é assim que o
-- usuário enxerga o seu dia: não existe "aba de remédio" na cabeça dele.
-- ------------------------------------------------------------------

CREATE OR REPLACE VIEW tela_proximos_avisos AS
SELECT o.id                AS ocorrencia_id,
       l.conta_id,
       l.origem,
       o.momento,
       o.situacao,
       COALESCE(m.nome, c.titulo)          AS titulo,
       COALESCE(m.dose,  c.local)          AS complemento,
       c.categoria
FROM       vivamais.ocorrencia_lembrete o
JOIN       vivamais.lembrete     l ON l.id = o.lembrete_id
LEFT JOIN  vivamais.posologia    p ON p.id = l.posologia_id
LEFT JOIN  vivamais.medicamento  m ON m.id = p.medicamento_id
LEFT JOIN  vivamais.compromisso  c ON c.id = l.compromisso_id
WHERE  o.momento BETWEEN now() - interval '2 hours' AND now() + interval '24 hours'
  AND  o.situacao IN ('AGENDADA', 'AVISADA')
ORDER  BY o.momento;

COMMENT ON VIEW tela_proximos_avisos IS
    'Remédios e compromissos a avisar nas próximas 24 horas, numa lista única. Inclui as 2 horas anteriores: o que venceu há pouco ainda interessa.';

-- ------------------------------------------------------------------
-- Tela Emergência — ordem de acionamento
-- ------------------------------------------------------------------

CREATE OR REPLACE VIEW tela_emergencia AS
SELECT ct.conta_id,
       ct.id AS contato_id,
       ct.nome,
       ct.telefone,
       ct.parentesco,
       ct.ordem,
       ct.acompanha_trajeto
FROM   vivamais.contato_confianca ct
WHERE  ct.recebe_emergencia
ORDER  BY ct.conta_id, ct.ordem;

COMMENT ON VIEW tela_emergencia IS 'Contatos que recebem emergência, já na ordem em que devem ser chamados.';

-- ------------------------------------------------------------------
-- Modo Companhia — o que está acontecendo agora
-- ------------------------------------------------------------------

CREATE OR REPLACE VIEW tela_companhia_ativa AS
SELECT t.id AS trajeto_id,
       t.conta_id,
       t.destino,
       t.iniciado_em,
       t.previsao_minutos,
       ct.nome     AS contato_nome,
       ct.telefone AS contato_telefone,
       ultimo.latitude,
       ultimo.longitude,
       ultimo.registrado_em AS posicao_em,
       round(extract(epoch FROM now() - t.iniciado_em) / 60)::integer AS minutos_em_curso,
       (t.previsao_minutos IS NOT NULL
        AND now() > t.iniciado_em + make_interval(mins => t.previsao_minutos)) AS passou_do_previsto
FROM        vivamais.trajeto t
LEFT JOIN   vivamais.contato_confianca ct ON ct.id = t.contato_id
LEFT JOIN   LATERAL (
                SELECT pt.latitude, pt.longitude, pt.registrado_em
                FROM   vivamais.ponto_trajeto pt
                WHERE  pt.trajeto_id = t.id
                ORDER  BY pt.registrado_em DESC
                LIMIT  1
            ) ultimo ON true
WHERE t.situacao = 'EM_ANDAMENTO';

COMMENT ON VIEW tela_companhia_ativa IS
    'Trajetos em curso com a última posição conhecida. "passou_do_previsto" é o gatilho do aviso ao contato.';

-- ------------------------------------------------------------------
-- Relatório — a semana do titular
--
-- O documento do projeto lista "Relatórios e histórico" como funcionalidade
-- de prioridade média. Esta view entrega o essencial dela sem exigir
-- nenhuma tabela nova.
-- ------------------------------------------------------------------

CREATE OR REPLACE VIEW relatorio_semana AS
WITH janela AS (
    SELECT current_date - 6 AS de, current_date AS ate
),
avisos AS (
    SELECT l.conta_id,
           count(*) FILTER (WHERE o.situacao <> 'DISPENSADA')     AS avisos_dados,
           count(*) FILTER (WHERE o.situacao =  'CONFIRMADA')     AS avisos_confirmados,
           count(*) FILTER (WHERE o.situacao =  'NAO_CONFIRMADA') AS avisos_sem_resposta
    FROM   vivamais.ocorrencia_lembrete o
    JOIN   vivamais.lembrete l ON l.id = o.lembrete_id
    CROSS  JOIN janela j
    WHERE  o.momento::date BETWEEN j.de AND j.ate
    GROUP  BY l.conta_id
),
agenda AS (
    SELECT c.conta_id,
           count(*) FILTER (WHERE c.situacao <> 'CANCELADO') AS compromissos,
           count(*) FILTER (WHERE c.situacao =  'CONCLUIDO') AS compromissos_cumpridos
    FROM   vivamais.compromisso c
    CROSS  JOIN janela j
    WHERE  c.inicio::date BETWEEN j.de AND j.ate
    GROUP  BY c.conta_id
),
saidas AS (
    SELECT t.conta_id, count(*) AS trajetos
    FROM   vivamais.trajeto t
    CROSS  JOIN janela j
    WHERE  t.iniciado_em::date BETWEEN j.de AND j.ate
    GROUP  BY t.conta_id
)
SELECT ct.id   AS conta_id,
       ct.nome AS titular,
       COALESCE(a.avisos_dados, 0)            AS avisos_dados,
       COALESCE(a.avisos_confirmados, 0)      AS avisos_confirmados,
       COALESCE(a.avisos_sem_resposta, 0)     AS avisos_sem_resposta,
       round(100.0 * COALESCE(a.avisos_confirmados, 0)
             / NULLIF(COALESCE(a.avisos_dados, 0), 0), 1) AS percentual_confirmado,
       COALESCE(g.compromissos, 0)            AS compromissos,
       COALESCE(g.compromissos_cumpridos, 0)  AS compromissos_cumpridos,
       COALESCE(s.trajetos, 0)                AS trajetos
FROM       vivamais.conta ct
LEFT JOIN  avisos a ON a.conta_id = ct.id
LEFT JOIN  agenda g ON g.conta_id = ct.id
LEFT JOIN  saidas s ON s.conta_id = ct.id;

COMMENT ON VIEW relatorio_semana IS
    'Resumo dos últimos 7 dias: avisos, agenda e saídas. Alimenta a tela de histórico do titular.';
