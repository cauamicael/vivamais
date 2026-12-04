# VIVA+ — API (Spring Boot)

Back-end do **VIVA+**, aplicativo de apoio para pessoas com 60 anos ou mais.
Java 17 · Spring Boot 3.3 · Hibernate · PostgreSQL · Flyway.

---

## Como rodar

```bash
mvn package

BANCO_URL=jdbc:postgresql://localhost:5432/vivamais \
BANCO_USUARIO=postgres BANCO_SENHA=postgres \
java -jar target/vivamais-api-1.0.0.jar
```

> **Windows (PowerShell):** defina as variáveis antes, uma por linha
> (`$env:BANCO_URL="jdbc:postgresql://localhost:5432/vivamais"`), e depois rode o `java -jar`.

A API sobe na **porta 8090** — escolhida para não brigar com outros projetos da turma.

**O Flyway cria o banco sozinho.** Aponte para uma base vazia e as seis migrações são aplicadas na
subida, no esquema `vivamais`. Se o banco já foi montado pelo `aplicar.sql` do projeto
`vivamais-banco`, suba com `FLYWAY_ATIVO=false`.

Para ter dados na tela, carregue o cenário de demonstração:

```bash
psql -d vivamais -f ../vivamais-banco/banco/dados/D1__demonstracao.sql
```

### Variáveis

| Variável | Padrão | Para quê |
|---|---|---|
| `BANCO_URL` | `jdbc:postgresql://localhost:5432/vivamais` | Conexão |
| `BANCO_USUARIO` / `BANCO_SENHA` | `postgres` / `postgres` | Credenciais |
| `FLYWAY_ATIVO` | `true` | `false` quando o esquema já existe |
| `ORIGENS` | `localhost:8081, 19006, 5173` | CORS do app e das ferramentas |
| `RETENCAO_LOCALIZACAO_DIAS` | `7` | Prazo de descarte das posições |

---

## Rotas

Tudo sob `/v1`. O identificador da conta é o do titular (uso individual: o app é da própria
pessoa 60+).

### Agenda

| Método | Rota | O que faz |
|---|---|---|
| `GET` | `/v1/contas/{conta}/agenda` | Compromissos do dia (`?data=AAAA-MM-DD` para outro dia) |
| `POST` | `/v1/contas/{conta}/agenda` | Cadastra compromisso (com `avisarAntesMinutos`, já cria o lembrete) |
| `PATCH` | `/v1/compromissos/{id}/concluir` | Marca como cumprido |
| `PATCH` | `/v1/compromissos/{id}/reabrir` | Desfaz a conclusão |
| `DELETE` | `/v1/compromissos/{id}` | Cancela (sai da agenda, fica no histórico) |

### Lembretes

| Método | Rota | O que faz |
|---|---|---|
| `GET` | `/v1/contas/{conta}/avisos` | Remédios e compromissos das próximas 24h, numa lista só |
| `PATCH` | `/v1/avisos/{id}/confirmar` | "Já tomei" — também desconta o estoque do remédio |
| `PATCH` | `/v1/avisos/{id}/dispensar` | Descartado de propósito (não conta como falha) |
| `PATCH` | `/v1/avisos/{id}/exibido` | O aparelho mostrou o aviso |

### Emergência

| Método | Rota | O que faz |
|---|---|---|
| `GET` | `/v1/contas/{conta}/contatos` | Rede de confiança |
| `POST` | `/v1/contas/{conta}/contatos` | Cadastra contato |
| `DELETE` | `/v1/contatos/{id}` | Remove contato |
| `GET` | `/v1/contas/{conta}/emergencia` | Quem será chamado, **na ordem** |
| `POST` | `/v1/contas/{conta}/emergencia` | Registra o acionamento |
| `GET` | `/v1/contas/{conta}/emergencia/historico` | Últimos acionamentos |

### Modo Companhia

| Método | Rota | O que faz |
|---|---|---|
| `POST` | `/v1/contas/{conta}/trajetos` | Inicia a saída acompanhada |
| `POST` | `/v1/trajetos/{id}/posicoes` | Envia uma posição |
| `PATCH` | `/v1/trajetos/{id}/encerrar` | Chegou |
| `PATCH` | `/v1/trajetos/{id}/interromper` | Encerrado sem chegada confirmada |
| `GET` | `/v1/contas/{conta}/companhia` | Acompanhamento em curso (204 se não houver) |
| `GET` | `/v1/contas/{conta}/trajetos` | Histórico de saídas |

### Meu perfil

| Método | Rota | O que faz |
|---|---|---|
| `GET` | `/v1/contas/{conta}/perfil` | Titular, acessibilidade e consentimentos |
| `PUT` | `/v1/contas/{conta}/acessibilidade` | Fonte, contraste, voz, som e vibração |
| `POST` | `/v1/contas/{conta}/consentimentos` | Concede (registra a versão do termo) |
| `DELETE` | `/v1/contas/{conta}/consentimentos/{finalidade}` | Revoga sem apagar o histórico |
| `GET` | `/v1/contas/{conta}/resumo-semana` | Avisos, agenda e saídas dos últimos 7 dias |

---

## Erros: ProblemDetail (RFC 7807)

Todo erro volta no mesmo envelope, com `detail` em português e pronto para a tela:

```json
{
  "type": "https://vivamais.app/erros/regra-do-produto",
  "title": "Operação não permitida",
  "status": 409,
  "detail": "O Modo Companhia precisa da sua autorização para usar a localização. Ative em Meu perfil e tente de novo.",
  "instance": "/v1/contas/2222.../trajetos",
  "origem": "banco de dados"
}
```

Esse é o ponto de arquitetura que vale explicar na apresentação: **as regras sensíveis vivem no
banco**, em gatilhos e restrições, e não em verificações espalhadas pelos serviços. O
`TratadorDeErros` traduz cada violação conhecida numa frase que o idoso entende. Resultado: uma
rota nova criada amanhã não consegue furar a regra do consentimento, porque não é o código Java
que a guarda.

Erro de validação de campo volta com o mapa `campos`:

```json
{
  "status": 400,
  "title": "Dados inválidos",
  "campos": { "titulo": "tamanho deve ser entre 2 e 120" }
}
```

---

## Organização do código

```
br.edu.uninassau.vivamais
├── dominio/        entidades com comportamento (concluir, revogar, encerrar) e os tipos do banco
├── repositorio/    Spring Data; projecao/ lê as views do banco
├── payload/        records de entrada e saída (o que trafega em JSON)
├── servico/        regras de aplicação e transações
├── recurso/        controladores REST
├── erro/           exceções e o tratador ProblemDetail
└── config/         CORS
```

As entidades **não têm setters**: mudam de estado por métodos que dizem o que aconteceu
(`concluir()`, `dispensar()`, `interromper()`, `descontarDose()`). Isso mantém num lugar só as
transições válidas e evita que um serviço qualquer coloque o objeto num estado que o banco vai
recusar.

---

## Verificação executada em 24/11/2026

Rodado contra PostgreSQL 16.4, com o banco criado **pelo próprio Flyway** a partir de uma base
vazia.

| Prova | Resultado |
|---|---|
| `mvn package` | sem erros |
| Flyway numa base vazia | 6 migrações aplicadas, esquema `vivamais` na versão 6 |
| `GET /` | `{"aplicacao":"VIVA+ API","situacao":"no ar"}` |
| `GET /agenda` | 07:30 Caminhada na praça · 09:00 Pagar a conta de luz |
| `POST /agenda` com aviso | 201, compromisso e lembrete criados na mesma transação |
| `POST /agenda` com título de 1 letra | 400 com `campos.titulo` |
| `GET /avisos` | 3 avisos (2 remédios + 1 consulta), remédio e agenda na mesma lista |
| `PATCH /avisos/{id}/confirmar` | 204, e o estoque da Losartana caiu de 18 para 17 |
| `POST /trajetos` (João, sem consentimento) | **409** com a mensagem do Modo Companhia |
| `POST /consentimentos` + `POST /trajetos` (João) | consentimento vigente, trajeto iniciado |
| `POST /trajetos` (Maria, já em curso) | 409 "Já existe uma saída em andamento" |
| `POST /emergencia` sem informar contato | acionou a Juliana, primeira da ordem |
| `GET /companhia` | trajeto em curso, última posição e minutos decorridos |
| `GET /resumo-semana` | 14 avisos, 12 confirmados, 2 sem resposta — 85,7% |
| `historico_evento` | consentimento, emergência e trajeto registrados pelos gatilhos |

### Dois bugs encontrados nesses testes, já corrigidos

1. **Literal de enum em JPQL.** `c.situacao <> SituacaoCompromisso.CANCELADO` escrito direto na
   consulta vira um cast ao nome do tipo *Java* (`::SituacaoCompromisso`), que não existe no
   PostgreSQL — erro 500 na agenda. A situação passou a ser **parâmetro**.
2. **Horário em UTC.** O driver entrega `timestamptz` já normalizado, então "07:30" aparecia como
   "10:30" no cartão da agenda. A conversão para o fuso local foi para o payload.
