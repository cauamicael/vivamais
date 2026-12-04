# Como testar o VIVA+

Roteiro para a equipe reproduzir, na própria máquina, as três camadas do projeto. Os comandos
abaixo são os que foram realmente executados — se algum falhar aí, me chame com a mensagem de
erro.

As seções são independentes: quem só mexe no aplicativo pode pular direto para a parte 3.

---

## 0. O que você precisa

| Ferramenta | Versão usada | Para quê |
|---|---|---|
| PostgreSQL | 16.4 | banco |
| JDK | 17 | API |
| Maven | 3.9.9 | build da API |
| Node | 20+ | aplicativo |
| Expo Go (celular) | — | abrir o app |

---

## 1. Banco de dados

```bash
cd vivamais-banco

createdb vivamais
psql -d vivamais -v ON_ERROR_STOP=1 -f banco/aplicar.sql
```

Termina imprimindo `-- VIVA+ pronto.` Tudo vive no esquema **`vivamais`**, então lembre do
`search_path` ao consultar:

```sql
SET search_path TO vivamais, public;
```

### Confira as telas

```sql
SELECT titulo, horario, situacao FROM tela_agenda_hoje;
SELECT titulo, complemento, momento FROM tela_proximos_avisos;
SELECT destino, contato_nome, minutos_em_curso, passou_do_previsto FROM tela_companhia_ativa;
SELECT titular, avisos_dados, avisos_confirmados, percentual_confirmado FROM relatorio_semana;
```

Esperado no cenário de demonstração:

- agenda de hoje com **Caminhada na praça (07:30)** e **Pagar a conta de luz (09:00, cumprido)**;
- cinco avisos nas próximas 24 horas, misturando remédio e consulta;
- um trajeto em curso da Maria, com a última posição e os minutos decorridos;
- no resumo da Maria: **14 avisos, 12 confirmados, 2 sem resposta — 85,7%**.

### Prove as regras

Estas devem ser **recusadas pelo banco**. Se alguma passar, é bug — me avise.

```sql
-- 1. João não autorizou localização: o Modo Companhia é bloqueado no banco
INSERT INTO trajeto (conta_id, destino)
VALUES ('22222222-2222-4222-8222-222222222222', 'Mercado');

-- 2. Maria já tem uma saída em andamento; só pode haver uma
INSERT INTO trajeto (conta_id, destino)
VALUES ('11111111-1111-4111-8111-111111111111', 'Farmácia');

-- 3. Posição enviada depois que a saída foi encerrada
INSERT INTO ponto_trajeto (trajeto_id, latitude, longitude)
SELECT id, -10.9, -37.0 FROM trajeto WHERE situacao = 'CONCLUIDO' LIMIT 1;

-- 4. Telefone fora do formato (domínio telefone_br)
INSERT INTO contato_confianca (conta_id, nome, telefone, ordem)
VALUES ('11111111-1111-4111-8111-111111111111', 'Teste', 'abc', 5);

-- 5. Posologia que não fecha o dia
INSERT INTO posologia (medicamento_id, intervalo_horas, primeira_dose)
SELECT id, 5, '07:00' FROM medicamento LIMIT 1;
```

E estas devem **funcionar**, mostrando os gatilhos trabalhando sozinhos:

```sql
-- Conclusão: o banco carimba a data
UPDATE compromisso SET situacao = 'CONCLUIDO'
WHERE titulo = 'Caminhada na praça' AND inicio::date = current_date;

SELECT situacao, concluido_em FROM compromisso
WHERE titulo = 'Caminhada na praça' AND inicio::date = current_date;

-- Reabrir: o banco limpa a data
UPDATE compromisso SET situacao = 'AGENDADO'
WHERE titulo = 'Caminhada na praça' AND inicio::date = current_date;
```

### Rotinas de manutenção

```sql
SELECT gerar_ocorrencias_do_dia('11111111-1111-4111-8111-111111111111', current_date + 2);
SELECT gerar_ocorrencias_do_dia('11111111-1111-4111-8111-111111111111', current_date + 2);
-- a segunda chamada devolve 0: a função não duplica

SELECT encerrar_ocorrencias_vencidas(90);   -- fecha avisos vencidos sem resposta
SELECT descartar_pontos_antigos(7);         -- retenção da localização (LGPD)
```

E a trilha dos eventos sensíveis:

```sql
SELECT evento, count(*) FROM historico_evento GROUP BY evento ORDER BY evento;
```

---

## 2. API

```bash
cd vivamais-api
mvn package
```

**O Flyway monta o banco sozinho.** Aponte para uma base vazia:

```bash
createdb vivamais_api

BANCO_URL=jdbc:postgresql://localhost:5432/vivamais_api \
BANCO_USUARIO=postgres BANCO_SENHA=postgres \
java -jar target/vivamais-api-1.0.0.jar
```

Depois carregue o cenário:

```bash
psql -d vivamais_api -f ../vivamais-banco/banco/dados/D1__demonstracao.sql
```

> Se preferir usar o banco criado pelo `aplicar.sql` na parte 1, suba com
> `FLYWAY_ATIVO=false` — senão o Flyway tenta aplicar migrações que já estão lá.

> **Windows (PowerShell):** defina as variáveis antes, uma por linha
> (`$env:BANCO_URL="jdbc:postgresql://localhost:5432/vivamais_api"`), e depois rode o `java -jar`.

A API sobe na **porta 8090**.

### Exercite as rotas

```bash
MARIA=11111111-1111-4111-8111-111111111111
JOAO=22222222-2222-4222-8222-222222222222
API=http://localhost:8090/v1

curl $API/contas/$MARIA/perfil
curl $API/contas/$MARIA/agenda
curl $API/contas/$MARIA/avisos
curl $API/contas/$MARIA/emergencia
curl $API/contas/$MARIA/companhia
curl $API/contas/$MARIA/resumo-semana

# Cadastrar compromisso — repare no fuso na data
curl -X POST $API/contas/$MARIA/agenda \
  -H "Content-Type: application/json" \
  -d '{"titulo":"Fisioterapia","categoria":"ATIVIDADE","local":"Clínica Movimento",
       "inicio":"2026-12-01T15:00:00-03:00","avisarAntesMinutos":60}'
```

| Chamada | Esperado |
|---|---|
| `POST /agenda` válido | `201` com o compromisso e o lembrete criados juntos |
| `POST /agenda` com título de 1 letra | `400` com o mapa `campos` |
| `POST /agenda` com data **sem fuso** | `400` explicando que falta o fuso |
| `PATCH /avisos/{id}/confirmar` | `204` — e o estoque do remédio cai 1 |
| `DELETE /compromissos/{id}` | `204`; sai da agenda, fica no histórico |
| `GET /companhia` sem saída em curso | `204` |

### A prova que vale mostrar na apresentação

```bash
# João não autorizou localização
curl -X POST $API/contas/$JOAO/trajetos \
  -H "Content-Type: application/json" \
  -d '{"destino":"Mercado","previsaoMinutos":30}'
```

Resposta — **409**, no formato ProblemDetail (RFC 7807), com a frase pronta para a tela:

```json
{
  "type": "https://vivamais.app/erros/regra-do-produto",
  "title": "Operação não permitida",
  "status": 409,
  "detail": "O Modo Companhia precisa da sua autorização para usar a localização. Ative em Meu perfil e tente de novo.",
  "origem": "banco de dados"
}
```

Quem recusou foi o **banco**, por gatilho. A API apenas traduziu. É por isso que uma rota nova,
escrita por qualquer um de nós amanhã, não consegue furar a regra.

Depois autorize e repita, para ver o outro lado:

```bash
curl -X POST $API/contas/$JOAO/consentimentos \
  -H "Content-Type: application/json" \
  -d '{"finalidade":"LOCALIZACAO","versaoTermo":"termo-2026.1"}'
```

---

## 3. Aplicativo

```bash
cd vivamais-app
npm install
npx expo start
```

Abra no **Expo Go**. Sem configurar nada, roda em modo demonstração com dados locais.

Para falar com a API:

```bash
cp .env.example .env
# EXPO_PUBLIC_API=http://SEU_IP_LOCAL:8090
```

Use o **IP da máquina na rede**, nunca `localhost`. Se a tela não mudar, o app caiu de volta para
o modo local — quase sempre é IP errado ou firewall.

### Teste automático antes de abrir no celular

```bash
npm run testar-api
API=http://192.168.0.10:8090 npm run testar-api   # API em outra máquina
```

Esperado: **22 verificações ok, 0 falhas**. O teste importa o próprio serviço que as telas usam,
cadastra, conclui e remove de verdade, e termina confirmando que o trajeto sem consentimento é
recusado com uma frase legível.

Sai com código 0 (tudo certo) ou 1 (alguma falha), então serve para CI depois.

### O que olhar em cada tela

**Início**

- [ ] remédios e compromissos aparecem na **mesma lista**, em ordem de horário;
- [ ] cada cartão traz ícone **e** palavra ("Remédio", "Consulta"), não só cor;
- [ ] "Já fiz" tira o item da lista;
- [ ] o botão **Emergência** fica fixo no rodapé e não some ao rolar.

**Minha agenda**

- [ ] "Marcar compromisso" abre um formulário curto;
- [ ] digitar `1430` no horário vira `14:30` sozinho, com teclado numérico;
- [ ] salvar sem título mostra erro em letra grande;
- [ ] com "me avise uma hora antes" marcado, o aviso aparece na tela Início.

**Emergência**

- [ ] os contatos vêm na ordem de acionamento, com o número **escrito e grande**;
- [ ] não há diálogo de "tem certeza?" — é proposital;
- [ ] o bloco do SAMU 192 aparece no fim.

**Modo Companhia**

- [ ] sem autorização de localização, aparece a mensagem vinda do servidor;
- [ ] com autorização, a saída começa e mostra os minutos decorridos;
- [ ] "Cheguei bem" encerra.

**Meu perfil**

- [ ] cinco tamanhos de letra, com amostra "Aa" em cada um;
- [ ] os consentimentos aparecem em português comum, dizendo se estão valendo;
- [ ] o resumo da semana bate com o que o banco mostrou na parte 1.

### O que eu não consigo verificar daqui

**O comportamento em aparelho real.** O app foi compilado e testado contra a API, mas área
segura, teclado, leitor de tela e toque só se provam no celular. Quem abrir no Expo Go, por
favor confirme — e mande print se algo ficar estranho em algum modelo.

---

## 4. Problemas comuns

| Sintoma | Causa provável |
|---|---|
| `relation "conta" does not exist` | Faltou `SET search_path TO vivamais, public` |
| Flyway reclama de migração já aplicada | Banco veio do `aplicar.sql`; suba com `FLYWAY_ATIVO=false` |
| `400` ao cadastrar compromisso | Data e hora sem o fuso (`-03:00`) |
| App não muda ao configurar a API | `localhost` em vez do IP da rede; o app voltou ao modo local |
| Porta 8090 ocupada | Outro processo Java rodando |
| `createdb: command not found` | O `bin` do PostgreSQL não está no PATH |

---

Dúvidas, me chamem.
