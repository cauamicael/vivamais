# VIVA+ — Banco de Dados (PostgreSQL)

Camada de dados do **VIVA+**, aplicativo de apoio para pessoas com 60 anos ou mais.
Modelagem feita a partir da Oficina de Incepção Lean registrada no Miro: Lembretes, Agenda,
Modo Companhia e Contato de emergência.

> **Objetivo do produto:** promover autonomia, segurança e qualidade de vida, facilitando a
> organização da rotina e o acesso a apoio no dia a dia.

---

## Como executar

```bash
createdb vivamais
psql -d vivamais -v ON_ERROR_STOP=1 -f banco/aplicar.sql
```

Execute a partir da pasta raiz (`vivamais-banco/`). O `aplicar.sql` roda as seis migrações e os
dados de demonstração, nesta ordem. Para subir migração por migração:

```bash
psql -d vivamais -v ON_ERROR_STOP=1 -f banco/migracoes/V1__fundacao.sql
psql -d vivamais -v ON_ERROR_STOP=1 -f banco/migracoes/V2__pessoas.sql
psql -d vivamais -v ON_ERROR_STOP=1 -f banco/migracoes/V3__agenda.sql
psql -d vivamais -v ON_ERROR_STOP=1 -f banco/migracoes/V4__lembretes.sql
psql -d vivamais -v ON_ERROR_STOP=1 -f banco/migracoes/V5__companhia_e_emergencia.sql
psql -d vivamais -v ON_ERROR_STOP=1 -f banco/migracoes/V6__consultas.sql
psql -d vivamais -v ON_ERROR_STOP=1 -f banco/dados/D1__demonstracao.sql
```

Os arquivos seguem o padrão de nomes do **Flyway** (`V1__`, `V2__`…), então a mesma pasta pode ser
usada pelo back-end sem renomear nada.

---

## Estrutura

```
vivamais-banco/
├── banco/
│   ├── aplicar.sql                       -- executa tudo na ordem
│   ├── migracoes/
│   │   ├── V1__fundacao.sql              -- esquema, domínios, tipos
│   │   ├── V2__pessoas.sql               -- conta, acessibilidade, confiança, consentimento
│   │   ├── V3__agenda.sql                -- compromissos, medicamentos, posologia
│   │   ├── V4__lembretes.sql             -- lembretes, ocorrências e geração
│   │   ├── V5__companhia_e_emergencia.sql-- trajetos, localização, emergência, histórico
│   │   └── V6__consultas.sql             -- views que as telas consomem
│   └── dados/
│       └── D1__demonstracao.sql          -- cenário das três personas
└── docs/
    └── MODELO.md                         -- dicionário de dados e decisões
```

As migrações são organizadas **por área do produto**, não por tipo de objeto: cada arquivo traz
suas tabelas já com índices, restrições e gatilhos. Quem for mexer no Modo Companhia abre um
arquivo só.

---

## Decisões que valem conhecer antes de usar

**Esquema próprio.** Tudo vive em `vivamais`, não em `public`. Lembre do `search_path`:

```sql
SET search_path TO vivamais, public;
```

**Domínios no lugar de validação repetida.** `telefone_br`, `endereco_email`, `rotulo`, `latitude`
e `longitude` são domínios. A regra de formato é escrita uma vez e nenhuma tabela consegue
esquecer de aplicá-la.

**O banco exige consentimento.** Um `INSERT` em `trajeto` **falha** se não houver consentimento
vigente de `LOCALIZACAO` para aquela conta. Não é uma convenção do back-end: é um gatilho. O mesmo
vale para posições enviadas depois que o trajeto foi encerrado.

**Localização tem prazo de validade.** `descartar_pontos_antigos(dias)` apaga as posições além do
prazo de retenção e preserva o trajeto (destino, início, fim). Agende essa função; o padrão
sugerido é 7 dias.

**A repetição do remédio é por intervalo.** `posologia` guarda `intervalo_horas` e
`primeira_dose` — "de 8 em 8 horas a partir das 06:00" —, que é como a receita é escrita. Os
intervalos aceitos (4, 6, 8, 12, 24) são os que fecham em 24 horas, para que o horário não "ande"
de um dia para o outro e confunda o usuário.

---

## Rotinas de manutenção

| Função | Quando rodar | O que faz |
|---|---|---|
| `gerar_ocorrencias_do_dia(conta, dia)` | diariamente, de madrugada | Cria os avisos de medicamento do dia. Pode rodar várias vezes: não duplica. |
| `encerrar_ocorrencias_vencidas(minutos)` | a cada hora | Marca como `NAO_CONFIRMADA` o aviso vencido sem resposta. A tolerância evita punir o remédio tomado com atraso. |
| `descartar_pontos_antigos(dias)` | diariamente | Aplica a retenção da localização. |

---

## Verificação rápida

```sql
SET search_path TO vivamais, public;

SELECT * FROM tela_agenda_hoje;        -- compromissos de hoje
SELECT * FROM tela_proximos_avisos;    -- remédios e compromissos das próximas 24h
SELECT * FROM tela_companhia_ativa;    -- trajeto em curso e última posição
SELECT * FROM tela_emergencia;         -- contatos na ordem de acionamento
SELECT * FROM relatorio_semana;        -- resumo dos últimos 7 dias
SELECT evento, count(*) FROM historico_evento GROUP BY evento;
```

E as regras, que **devem falhar**:

```sql
-- João não consentiu localização: o banco recusa o trajeto
INSERT INTO trajeto (conta_id, destino)
VALUES ('22222222-2222-4222-8222-222222222222', 'Mercado');

-- Maria já tem um trajeto em andamento: só pode haver um
INSERT INTO trajeto (conta_id, destino)
VALUES ('11111111-1111-4111-8111-111111111111', 'Farmácia');

-- Posição enviada para trajeto encerrado
INSERT INTO ponto_trajeto (trajeto_id, latitude, longitude)
SELECT id, -10.9, -37.0 FROM trajeto WHERE situacao = 'CONCLUIDO' LIMIT 1;
```

### Executado em 24/11/2026 (PostgreSQL 16.4)

| Prova | Resultado |
|---|---|
| `aplicar.sql` completo (V1–V6 + D1) | sem erros |
| `tela_proximos_avisos` | 5 avisos nas próximas 24h |
| `relatorio_semana` (Maria) | 14 avisos, 12 confirmados, 2 sem resposta — 85,7% |
| `tela_companhia_ativa` | trajeto em curso com última posição e tempo decorrido |
| Trajeto sem consentimento / duplicado / ponto em trajeto encerrado | recusados |
| Telefone, latitude, intervalo de posologia e vínculo de lembrete inválidos | recusados |
| `gerar_ocorrencias_do_dia` chamada duas vezes | 2 e depois 0 (idempotente) |
| `encerrar_ocorrencias_vencidas(90)` | fechou o aviso vencido |
| `descartar_pontos_antigos(0)` | 5 posições apagadas, trajetos preservados |
| `historico_evento` | consentimentos, trajetos e emergências registrados |

---

## Dados de demonstração

Três contas, com os identificadores fixos para que o app e os exemplos apontem sempre para os
mesmos dados:

| Persona | Conta | Situação no cenário |
|---|---|---|
| Maria, 70 | `11111111-1111-4111-8111-111111111111` | Rotina completa: remédios, agenda, trajeto em curso e um acionamento de emergência na semana. |
| João, 65 | `22222222-2222-4222-8222-222222222222` | **Não** consentiu localização — serve para demonstrar a regra do Modo Companhia. |
| Carlos, 62 | `33333333-3333-4333-8333-333333333333` | Uso leve, e um consentimento revogado no histórico. |

---

## Pendente de decisão com o grupo

Três pontos do documento do projeto ainda não têm resposta, e o banco assumiu a postura mais
protetiva até que o grupo decida:

1. **Retenção da localização.** Adotados 7 dias como padrão. Precisa ser confirmado e escrito no
   termo de uso.
2. **Rede social.** A matriz de priorização lista a funcionalidade, mas a definição do produto diz
   que o VIVA+ **não** é uma rede social. Não há nenhuma tabela para isso no modelo. Se o grupo
   decidir incluir algum compartilhamento, é modelagem nova.
3. **Monitoramento de saúde.** Sinais vitais aparecem na matriz com prioridade média. Não entraram
   neste recorte: registrar pressão e glicemia exige decidir antes o que o app faz com esses
   números — e o produto não pode sugerir conduta clínica.
