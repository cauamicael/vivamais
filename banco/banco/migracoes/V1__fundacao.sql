-- =====================================================================
-- VIVA+ | V1 — Fundação: esquema próprio, domínios e tipos
--
-- Tudo do VIVA+ vive no esquema "vivamais", e não no public: o banco pode
-- hospedar outras aplicações sem risco de colisão de nomes, e a concessão de
-- privilégios passa a ser feita de uma vez só, no esquema.
--
-- As regras de formato (telefone, e-mail, texto de tela) ficam em DOMÍNIOS.
-- Assim a validação é escrita uma única vez e vale para toda coluna que use
-- aquele domínio — nenhuma tabela pode "esquecer" de validar.
-- =====================================================================

CREATE SCHEMA IF NOT EXISTS vivamais;
SET search_path TO vivamais, public;

-- ------------------------------------------------------------------
-- Domínios
-- ------------------------------------------------------------------

-- Texto que aparece na tela do usuário 60+: nunca vazio e nunca longo
-- demais para caber num botão ou cartão com fonte ampliada.
CREATE DOMAIN rotulo AS text
    CHECK (length(btrim(VALUE)) BETWEEN 2 AND 120);
COMMENT ON DOMAIN rotulo IS 'Texto curto exibido ao usuário (2 a 120 caracteres, sem espaços nas pontas).';

-- Telefone brasileiro somente com dígitos (DDD + número). A máscara é
-- responsabilidade da interface; o banco guarda o dado limpo.
CREATE DOMAIN telefone_br AS text
    CHECK (VALUE ~ '^[1-9][0-9]{9,10}$');
COMMENT ON DOMAIN telefone_br IS 'DDD + número, apenas dígitos (10 ou 11 posições).';

CREATE DOMAIN endereco_email AS text
    CHECK (VALUE ~ '^[^@[:space:]]+@[^@[:space:]]+\.[^@[:space:]]+$');

-- Coordenadas do Modo Companhia.
CREATE DOMAIN latitude AS numeric(9,6) CHECK (VALUE BETWEEN -90 AND 90);
CREATE DOMAIN longitude AS numeric(9,6) CHECK (VALUE BETWEEN -180 AND 180);

-- ------------------------------------------------------------------
-- Tipos enumerados
-- ------------------------------------------------------------------

-- Agenda: o que é o compromisso (orienta ícone e cor na tela).
CREATE TYPE categoria_compromisso AS ENUM
    ('CONSULTA', 'EXAME', 'ATIVIDADE', 'TAREFA', 'SOCIAL');

CREATE TYPE situacao_compromisso AS ENUM
    ('AGENDADO', 'CONCLUIDO', 'CANCELADO');

-- Lembrete: de onde ele nasce. Um lembrete ou acompanha um horário de
-- medicamento, ou acompanha um compromisso da agenda — nunca os dois.
CREATE TYPE origem_lembrete AS ENUM ('MEDICAMENTO', 'COMPROMISSO');

-- Cada disparo previsto de um lembrete tem o seu próprio desfecho.
-- NAO_CONFIRMADA é o caso que interessa ao cuidado: o aviso foi dado e
-- ninguém respondeu.
CREATE TYPE situacao_ocorrencia AS ENUM
    ('AGENDADA', 'AVISADA', 'CONFIRMADA', 'NAO_CONFIRMADA', 'DISPENSADA');

CREATE TYPE situacao_trajeto AS ENUM
    ('EM_ANDAMENTO', 'CONCLUIDO', 'INTERROMPIDO');

-- LGPD: o consentimento é por finalidade, não um "aceito tudo".
CREATE TYPE finalidade_dado AS ENUM
    ('LOCALIZACAO', 'NOTIFICACAO', 'COMPARTILHAMENTO_CONTATOS');

CREATE TYPE tipo_acionamento AS ENUM ('LIGACAO', 'MENSAGEM', 'LOCALIZACAO');

-- ------------------------------------------------------------------
-- Função de manutenção de carimbo de alteração
-- (usada pelos gatilhos das tabelas que têm 'alterado_em')
-- ------------------------------------------------------------------

CREATE OR REPLACE FUNCTION marcar_alteracao()
RETURNS trigger
LANGUAGE plpgsql
-- Funções do VIVA+ fixam o search_path: um gatilho é executado com o
-- caminho de quem disparou a operação, e sem isso os tipos do esquema
-- 'vivamais' não seriam encontrados.
SET search_path = vivamais, pg_temp
AS $$
BEGIN
    NEW.alterado_em := now();
    RETURN NEW;
END;
$$;
