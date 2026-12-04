-- =====================================================================
-- VIVA+ | Aplicador completo (psql)
--
--   createdb vivamais
--   psql -d vivamais -v ON_ERROR_STOP=1 -f banco/aplicar.sql
--
-- Execute a partir da pasta raiz do projeto (vivamais-banco/).
-- =====================================================================

\echo '-- V1 fundação (esquema, domínios, tipos)'
\i banco/migracoes/V1__fundacao.sql

\echo '-- V2 pessoas (conta, acessibilidade, confiança, consentimento)'
\i banco/migracoes/V2__pessoas.sql

\echo '-- V3 agenda (compromissos, medicamentos, posologia)'
\i banco/migracoes/V3__agenda.sql

\echo '-- V4 lembretes (regras e ocorrências)'
\i banco/migracoes/V4__lembretes.sql

\echo '-- V5 companhia e emergência'
\i banco/migracoes/V5__companhia_e_emergencia.sql

\echo '-- V6 consultas publicadas'
\i banco/migracoes/V6__consultas.sql

\echo '-- D1 dados de demonstração'
\i banco/dados/D1__demonstracao.sql

\echo '-- VIVA+ pronto.'
