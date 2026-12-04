-- =====================================================================
-- VIVA+ | D1 — Dados de demonstração
--
-- Cenário construído sobre as três personas da oficina de incepção:
--   • Maria, 70 — quer segurança e autonomia na rotina (persona principal);
--   • João, 65  — precisa de ajuda com consultas e medicamentos;
--   • Carlos, 62 — quer manter uma rotina ativa e organizada.
--
-- Os identificadores das contas são FIXOS, para que o aplicativo e os
-- exemplos da documentação apontem sempre para os mesmos dados.
-- =====================================================================

SET search_path TO vivamais, public;

DO $$
DECLARE
    v_maria  CONSTANT uuid := '11111111-1111-4111-8111-111111111111';
    v_joao   CONSTANT uuid := '22222222-2222-4222-8222-222222222222';
    v_carlos CONSTANT uuid := '33333333-3333-4333-8333-333333333333';

    v_filha      uuid;
    v_vizinha    uuid;
    v_filho_joao uuid;

    v_losartana  uuid;
    v_vitamina   uuid;
    v_metformina uuid;

    v_pos_losartana  uuid;
    v_pos_vitamina   uuid;
    v_pos_metformina uuid;

    v_lembrete       uuid;
    v_consulta       uuid;
    v_trajeto_antigo uuid;

    d integer;
BEGIN
    -- ---------------------------------------------------------------
    -- Contas e acessibilidade
    -- ---------------------------------------------------------------
    INSERT INTO conta (id, nome, email, senha_hash, telefone, nascimento) VALUES
        (v_maria,  'Maria Betânia Souza',  'maria@exemplo.com',
         '$2a$10$DEMOdemoDEMOdemoDEMOdemoDEMOdemoDEMOdemoDEM', '79988770001', '1956-03-18'),
        (v_joao,   'João Siqueira Lima',   'joao@exemplo.com',
         '$2a$10$DEMOdemoDEMOdemoDEMOdemoDEMOdemoDEMOdemoDEM', '79988770002', '1961-07-02'),
        (v_carlos, 'Carlos Alberto Nunes', 'carlos@exemplo.com',
         '$2a$10$DEMOdemoDEMOdemoDEMOdemoDEMOdemoDEMOdemoDEM', '79988770003', '1964-11-25');

    INSERT INTO preferencia_acessibilidade (conta_id, escala_texto, alto_contraste, leitura_em_voz) VALUES
        (v_maria,  1.5, false, true),   -- Maria usa fonte ampliada e leitura em voz
        (v_joao,   1.8, true,  false),  -- João enxerga pouco: fonte grande e alto contraste
        (v_carlos, 1.0, false, false);  -- Carlos usa no padrão

    -- ---------------------------------------------------------------
    -- Rede de confiança
    -- ---------------------------------------------------------------
    INSERT INTO contato_confianca (conta_id, nome, telefone, parentesco, ordem, recebe_emergencia, acompanha_trajeto)
    VALUES (v_maria, 'Juliana Souza Matos', '79988771001', 'Filha', 1, true, true)
    RETURNING id INTO v_filha;

    INSERT INTO contato_confianca (conta_id, nome, telefone, parentesco, ordem, recebe_emergencia, acompanha_trajeto)
    VALUES (v_maria, 'Dona Lourdes (vizinha)', '79988771002', 'Vizinha', 2, true, false)
    RETURNING id INTO v_vizinha;

    INSERT INTO contato_confianca (conta_id, nome, telefone, parentesco, ordem, recebe_emergencia, acompanha_trajeto)
    VALUES (v_joao, 'Pedro Siqueira', '79988772001', 'Filho', 1, true, true)
    RETURNING id INTO v_filho_joao;

    INSERT INTO contato_confianca (conta_id, nome, telefone, parentesco, ordem, recebe_emergencia, acompanha_trajeto)
    VALUES (v_carlos, 'Sandra Nunes', '79988773001', 'Esposa', 1, true, true);

    -- ---------------------------------------------------------------
    -- Consentimentos (LGPD)
    --
    -- Maria consentiu tudo. João não autorizou localização — e é por isso
    -- que ele não aparece no Modo Companhia: a regra está no banco.
    -- ---------------------------------------------------------------
    INSERT INTO consentimento (conta_id, finalidade, versao_termo) VALUES
        (v_maria,  'LOCALIZACAO',               'termo-2026.1'),
        (v_maria,  'NOTIFICACAO',               'termo-2026.1'),
        (v_maria,  'COMPARTILHAMENTO_CONTATOS', 'termo-2026.1'),
        (v_joao,   'NOTIFICACAO',               'termo-2026.1'),
        (v_carlos, 'LOCALIZACAO',               'termo-2026.1'),
        (v_carlos, 'NOTIFICACAO',               'termo-2026.1');

    -- Carlos revogou o compartilhamento de contatos: histórico preservado.
    INSERT INTO consentimento (conta_id, finalidade, versao_termo, concedido_em, revogado_em)
    VALUES (v_carlos, 'COMPARTILHAMENTO_CONTATOS', 'termo-2025.2',
            now() - interval '200 days', now() - interval '30 days');

    -- ---------------------------------------------------------------
    -- Medicamentos e posologias
    -- ---------------------------------------------------------------
    INSERT INTO medicamento (conta_id, nome, dose, instrucao, estoque_atual, estoque_alerta)
    VALUES (v_maria, 'Losartana', '50 mg', 'Tomar com água, pela manhã.', 18, 10)
    RETURNING id INTO v_losartana;

    INSERT INTO medicamento (conta_id, nome, dose, instrucao, estoque_atual, estoque_alerta)
    VALUES (v_maria, 'Vitamina D', '2.000 UI', 'Depois do almoço.', 7, 10)   -- abaixo do alerta
    RETURNING id INTO v_vitamina;

    INSERT INTO medicamento (conta_id, nome, dose, instrucao, estoque_atual, estoque_alerta)
    VALUES (v_joao, 'Metformina', '850 mg', 'Após as refeições.', 40, 15)
    RETURNING id INTO v_metformina;

    INSERT INTO posologia (medicamento_id, intervalo_horas, primeira_dose, inicio)
    VALUES (v_losartana, 24, '07:00', current_date - 90)
    RETURNING id INTO v_pos_losartana;

    INSERT INTO posologia (medicamento_id, intervalo_horas, primeira_dose, inicio)
    VALUES (v_vitamina, 24, '13:00', current_date - 60)
    RETURNING id INTO v_pos_vitamina;

    INSERT INTO posologia (medicamento_id, intervalo_horas, primeira_dose, inicio)
    VALUES (v_metformina, 12, '08:00', current_date - 120)
    RETURNING id INTO v_pos_metformina;

    -- ---------------------------------------------------------------
    -- Lembretes de medicamento
    -- ---------------------------------------------------------------
    INSERT INTO lembrete (conta_id, origem, posologia_id, antecedencia_minutos, repetir_apos_minutos) VALUES
        (v_maria, 'MEDICAMENTO', v_pos_losartana,  0, 15),
        (v_maria, 'MEDICAMENTO', v_pos_vitamina,   0, NULL),
        (v_joao,  'MEDICAMENTO', v_pos_metformina, 0, 20);

    -- ---------------------------------------------------------------
    -- Agenda
    -- ---------------------------------------------------------------
    INSERT INTO compromisso (conta_id, titulo, categoria, local, inicio, duracao_minutos)
    VALUES (v_maria, 'Consulta com a cardiologista', 'CONSULTA',
            'Clínica São Lucas, Centro', (current_date + 1) + time '14:30', 60)
    RETURNING id INTO v_consulta;

    INSERT INTO compromisso (conta_id, titulo, categoria, local, inicio, duracao_minutos) VALUES
        (v_maria, 'Caminhada na praça', 'ATIVIDADE', 'Praça Fausto Cardoso',
         current_date + time '07:30', 40),
        (v_maria, 'Aniversário do Davi', 'SOCIAL', 'Casa da Juliana',
         (current_date + 3) + time '16:00', 180),
        (v_joao, 'Exame de sangue (em jejum)', 'EXAME', 'Laboratório Central',
         (current_date + 2) + time '07:00', 30),
        (v_carlos, 'Hidroginástica', 'ATIVIDADE', 'Academia Vida Ativa',
         current_date + time '18:00', 60);

    -- Compromisso já cumprido hoje (a situação faz o gatilho carimbar a conclusão)
    INSERT INTO compromisso (conta_id, titulo, categoria, local, inicio, duracao_minutos, situacao)
    VALUES (v_maria, 'Pagar a conta de luz', 'TAREFA', 'Lotérica do bairro',
            current_date + time '09:00', 20, 'CONCLUIDO');

    -- Lembrete do compromisso: avisa uma hora antes da consulta
    INSERT INTO lembrete (conta_id, origem, compromisso_id, antecedencia_minutos)
    VALUES (v_maria, 'COMPROMISSO', v_consulta, 60)
    RETURNING id INTO v_lembrete;

    INSERT INTO ocorrencia_lembrete (lembrete_id, momento)
    VALUES (v_lembrete, (current_date + 1) + time '13:30');

    -- ---------------------------------------------------------------
    -- Histórico de avisos de medicamento (hoje e os 6 dias anteriores)
    -- ---------------------------------------------------------------
    -- De ontem-6 até amanhã: o dia seguinte entra para que a tela de
    -- "próximos avisos" tenha conteúdo logo na abertura do app.
    FOR d IN -1..6 LOOP
        PERFORM gerar_ocorrencias_do_dia(v_maria, current_date - d);
        PERFORM gerar_ocorrencias_do_dia(v_joao,  current_date - d);
    END LOOP;

    -- Desfecho realista dos dias anteriores: Maria confirma quase sempre;
    -- a dose da tarde é a que escapa de vez em quando.
    UPDATE ocorrencia_lembrete o
       SET situacao = CASE
               WHEN extract(hour FROM o.momento) = 13 AND extract(day FROM o.momento)::int % 3 = 0
                    THEN 'NAO_CONFIRMADA'::situacao_ocorrencia
               ELSE 'CONFIRMADA'::situacao_ocorrencia
           END,
           avisado_em = o.momento
      FROM lembrete l
     WHERE l.id = o.lembrete_id
       AND o.momento < date_trunc('day', now());

    -- As doses de hoje que já passaram ficam confirmadas; as futuras, agendadas.
    UPDATE ocorrencia_lembrete o
       SET situacao = 'CONFIRMADA', avisado_em = o.momento
     WHERE o.momento::date = current_date
       AND o.momento < now()
       AND o.situacao = 'AGENDADA';

    -- ---------------------------------------------------------------
    -- Modo Companhia
    -- ---------------------------------------------------------------

    -- Saída de ontem, já encerrada. Os pontos são inseridos antes do
    -- encerramento, como acontece de verdade.
    INSERT INTO trajeto (conta_id, contato_id, destino, previsao_minutos, iniciado_em)
    VALUES (v_maria, v_filha, 'Feira do bairro', 45, now() - interval '1 day')
    RETURNING id INTO v_trajeto_antigo;

    INSERT INTO ponto_trajeto (trajeto_id, latitude, longitude, precisao_metros, registrado_em) VALUES
        (v_trajeto_antigo, -10.947200, -37.073500, 12.0, now() - interval '1 day'),
        (v_trajeto_antigo, -10.945800, -37.071900,  9.5, now() - interval '1 day' + interval '8 minutes'),
        (v_trajeto_antigo, -10.944100, -37.070300, 11.0, now() - interval '1 day' + interval '17 minutes');

    UPDATE trajeto
       SET situacao = 'CONCLUIDO',
           encerrado_em = now() - interval '1 day' + interval '38 minutes'
     WHERE id = v_trajeto_antigo;

    -- Saída em andamento agora, acompanhada pela filha.
    INSERT INTO trajeto (conta_id, contato_id, destino, previsao_minutos, iniciado_em)
    VALUES (v_maria, v_filha, 'Posto de saúde', 30, now() - interval '12 minutes')
    RETURNING id INTO v_trajeto_antigo;

    INSERT INTO ponto_trajeto (trajeto_id, latitude, longitude, precisao_metros, registrado_em) VALUES
        (v_trajeto_antigo, -10.947200, -37.073500, 10.0, now() - interval '12 minutes'),
        (v_trajeto_antigo, -10.946000, -37.072100,  8.0, now() - interval '5 minutes');

    -- ---------------------------------------------------------------
    -- Emergência: um episódio registrado na semana passada
    -- ---------------------------------------------------------------
    INSERT INTO acionamento_emergencia (conta_id, contato_id, tipo, acionado_em, observacao)
    VALUES (v_maria, v_filha, 'LIGACAO', now() - interval '5 days',
            'Tontura ao levantar. Filha atendeu e foi até a casa.');

    INSERT INTO acionamento_emergencia (conta_id, contato_id, tipo, acionado_em, observacao)
    VALUES (v_joao, v_filho_joao, 'MENSAGEM', now() - interval '20 days',
            'Dúvida sobre o horário do remédio novo.');
END $$;
