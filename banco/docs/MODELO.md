# VIVA+ — Modelo de dados

Documento técnico da camada de dados: o que cada tabela guarda, por que ela existe nesse formato
e onde ficam as regras que o banco faz valer sozinho.

---

## 1. Recorte

O modelo cobre as quatro funcionalidades que a oficina classificou como prioridade alta, mais a
acessibilidade e o consentimento, que atravessam todas elas:

| Funcionalidade do Miro | Onde está no banco |
|---|---|
| Lembretes | `lembrete`, `ocorrencia_lembrete`, `posologia` |
| Agenda | `compromisso` |
| Modo Companhia | `trajeto`, `ponto_trajeto` |
| Contato de emergência | `contato_confianca`, `acionamento_emergencia` |
| Acessibilidade (perfil) | `preferencia_acessibilidade` |
| Privacidade / LGPD | `consentimento`, `historico_evento` |

Ficaram **fora** deste recorte, por decisão a validar com o grupo: monitoramento de sinais vitais,
integrações externas e rede social.

---

## 2. Diagrama

```mermaid
erDiagram
    conta ||--o| preferencia_acessibilidade : configura
    conta ||--o{ contato_confianca          : "confia em"
    conta ||--o{ consentimento              : concede
    conta ||--o{ compromisso                : agenda
    conta ||--o{ medicamento                : toma
    medicamento ||--o{ posologia            : "é tomado conforme"
    conta ||--o{ lembrete                   : define
    compromisso ||--o{ lembrete             : origina
    posologia   ||--o{ lembrete             : origina
    lembrete ||--o{ ocorrencia_lembrete     : dispara
    conta ||--o{ trajeto                    : percorre
    contato_confianca ||--o{ trajeto        : acompanha
    trajeto ||--o{ ponto_trajeto            : registra
    conta ||--o{ acionamento_emergencia     : aciona
    contato_confianca ||--o{ acionamento_emergencia : recebe
    conta ||--o{ historico_evento           : gera
```

---

## 3. Dicionário de dados

### Pessoas e confiança

| Tabela | Finalidade | Destaques |
|---|---|---|
| `conta` | Titular do VIVA+ (a pessoa 60+) | E-mail único sem diferenciar maiúsculas; `senha_hash` gerado pela aplicação |
| `preferencia_acessibilidade` | Fonte, contraste, voz, som e vibração | `escala_texto` restrita a 1.0, 1.2, 1.5, 1.8 e 2.0 — valores em que a interface é desenhada e testada |
| `contato_confianca` | Rede de apoio do titular | `ordem` única por conta: na emergência não pode haver empate; `acompanha_trajeto` separa quem vê localização de quem só é chamado |
| `consentimento` | Autorização por finalidade (LGPD) | Índice parcial único garante **um** consentimento vigente por finalidade; revogados viram histórico |

### Agenda e medicamentos

| Tabela | Finalidade | Destaques |
|---|---|---|
| `compromisso` | Item da agenda | `categoria` orienta ícone e cor na tela; `CHECK` amarra `situacao` a `concluido_em` |
| `medicamento` | Remédio de uso do titular | `estoque_atual`/`estoque_alerta` permitem avisar **antes** de acabar |
| `posologia` | Como o remédio é tomado | Intervalo em horas + horário da primeira dose; só intervalos que fecham em 24h |

### Lembretes

| Tabela | Finalidade | Destaques |
|---|---|---|
| `lembrete` | A regra do aviso | Aponta para um compromisso **ou** para uma posologia, nunca os dois (`num_nonnulls`); `repetir_apos_minutos` define a insistência |
| `ocorrencia_lembrete` | Cada aviso concreto | `UNIQUE (lembrete, momento)` torna a geração reprocessável; `situacao` registra o desfecho |

### Companhia, emergência e trilha

| Tabela | Finalidade | Destaques |
|---|---|---|
| `trajeto` | Saída acompanhada | Um único em andamento por conta (índice parcial único); exige consentimento vigente |
| `ponto_trajeto` | Posições coletadas | Chave sequencial `bigint`: é a tabela que mais cresce; sujeita a descarte por retenção |
| `acionamento_emergencia` | Uso do botão de emergência | Sobrevive à remoção do contato (`ON DELETE SET NULL`), para não perder o episódio |
| `historico_evento` | Trilha somente-inserção | Só eventos sensíveis: trajetos, emergências e consentimentos |

### Views (o que as telas consomem)

| View | Entrega |
|---|---|
| `tela_agenda_hoje` | Compromissos de hoje, em ordem de horário |
| `tela_proximos_avisos` | Remédios e compromissos das próximas 24h, numa lista única |
| `tela_emergencia` | Contatos na ordem de acionamento |
| `tela_companhia_ativa` | Trajeto em curso, última posição e se passou do tempo previsto |
| `relatorio_semana` | Avisos, agenda e saídas dos últimos 7 dias |

O nome diz a **tela**, não a tabela: é o contrato com o back-end, e permite reorganizar tabelas
adiante sem reescrever a aplicação.

---

## 4. Normalização

O modelo está na **3ª Forma Normal**:

- nada de campo multivalorado — a rede de confiança, os horários de remédio e as posições de um
  trajeto são tabelas próprias, não listas dentro de uma coluna;
- nada de dependência parcial — todas as chaves primárias são simples (UUID, ou `bigint`
  sequencial nas duas tabelas de maior volume);
- nada de dependência transitiva — `ocorrencia_lembrete` não repete o nome do medicamento; ele
  vem por junção, e muda num lugar só.

Uma exceção consciente: `ocorrencia_lembrete.momento` poderia ser derivado da posologia. Ele é
materializado de propósito, porque o aviso precisa continuar existindo com o horário em que foi
dado mesmo que a receita mude depois.

---

## 5. Privacidade e LGPD

O VIVA+ trata dois dados delicados: **localização** e **contatos de familiares**. As proteções
estão no banco, não só no código da aplicação:

| Medida | Implementação |
|---|---|
| Consentimento específico por finalidade | `consentimento` + função `consentimento_vigente()` |
| Bloqueio efetivo sem consentimento | Gatilho em `trajeto`: o `INSERT` falha |
| Coleta limitada ao necessário | Gatilho em `ponto_trajeto`: posição só entra em trajeto em andamento |
| Prazo de retenção | `descartar_pontos_antigos(dias)` — apaga o rastro, preserva o trajeto |
| Revogação sem apagar histórico | `revogado_em` encerra o consentimento; o registro permanece |
| Rastreabilidade do que é sensível | `historico_evento`, somente inserção |
| Minimização na própria trilha | A trilha **não** registra posições, apenas início, fim e acionamentos |
| Superfície reduzida nas funções | Toda função fixa `SET search_path = vivamais, pg_temp` |

> O produto não guarda diagnóstico, nem conduta clínica, nem qualquer dado de saúde além do nome
> do medicamento e do horário. Isso é deliberado: o documento do projeto define que o VIVA+ **não
> substitui profissionais de saúde**, e o modelo de dados foi feito para não permitir essa deriva.

---

## 6. Decisões pendentes

| Assunto | Postura adotada no banco | O que falta decidir |
|---|---|---|
| Retenção de localização | 7 dias (padrão da função) | Prazo oficial e redação no termo |
| Rede social | Não modelada | Se entra, em que escopo |
| Monitoramento de saúde | Não modelado | O que o app faria com os números |
| Compartilhamento com o contato | Só durante trajeto em andamento | Se o contato terá acesso a algo além disso |
