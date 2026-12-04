# VIVA+

Aplicativo de apoio para pessoas com **60 anos ou mais** — autonomia e cuidado na rotina.
MVP Silver Economy · UNINASSAU Aracaju.

O VIVA+ reúne lembretes de medicação e de compromissos, agenda do dia, **Modo Companhia**
(acompanhamento de trajeto), **contato de emergência** e um perfil pensado para acessibilidade
(letra grande, ícone + palavra, leitor de tela). **Não usa IA** — por decisão de escopo do produto.

## Estrutura do repositório

```
vivamais/
├── api/      API REST (Java 17 + Spring Boot) — pacote br.edu.uninassau.vivamais
├── app/      Aplicativo (React Native / Expo SDK 51)
└── banco/    Banco de dados (PostgreSQL 16 · esquema "vivamais") + migrações e docs
```

| Parte | Tecnologia | Porta padrão |
|-------|-----------|--------------|
| `api`   | Java 17, Spring Boot, Flyway | 8090 |
| `app`   | React Native, Expo SDK 51, Nunito | 8081 (web) |
| `banco` | PostgreSQL 16, esquema `vivamais` | 5432 |

## Como rodar (resumo)

**1. Banco** — PostgreSQL 16 com um banco vazio; a API aplica as migrações (Flyway) ao subir.
Os scripts e a documentação estão em [`banco/`](banco/).

**2. API** (`api/`)
```bash
cd api
# configure as variáveis BANCO_URL / BANCO_USUARIO / BANCO_SENHA
mvn spring-boot:run
# ou: java -jar target/vivamais-api-1.0.0.jar
```

**3. App** (`app/`)
```bash
cd app
cp .env.example .env     # ajuste EXPO_PUBLIC_API para o endereço da API
npm install
npm start                # ou: npm run web
```

> Os `README.md` de cada subpasta trazem os detalhes de configuração.

## Identidade visual

- Tipografia: **Nunito**
- Cores: azul `#123B6D` + âmbar `#D97A1E`

---

*Projeto acadêmico — MVP Silver Economy, UNINASSAU Aracaju.*
