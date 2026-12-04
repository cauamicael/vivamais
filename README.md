<div align="center">

# VIVA+

**Autonomia e cuidado na rotina de quem tem 60 anos ou mais.**

MVP Silver Economy · UNINASSAU Aracaju

![Java](https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-6DB33F?logo=springboot&logoColor=white)
![React Native](https://img.shields.io/badge/React%20Native-Expo%20SDK%2051-000020?logo=expo&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-migra%C3%A7%C3%B5es-CC0200?logo=flyway&logoColor=white)
![License](https://img.shields.io/badge/licen%C3%A7a-MIT-green)

</div>

---

O **VIVA+** reúne, num app simples e acessível, o que a pessoa 60+ precisa no dia a dia:
lembretes de **remédios** e **compromissos**, a **agenda do dia**, o **Modo Companhia**
(acompanhamento de uma saída de casa) e o **contato de emergência**. Tudo pensado para quem
enxerga pouco, tem pouca intimidade com telas ou a mão trêmula.

> **Decisão de escopo:** o VIVA+ **não usa IA**. O valor está na clareza, na acessibilidade e na
> confiabilidade dos lembretes — não em respostas geradas.

## 📱 As telas

| Início | Minha agenda | Modo Companhia |
|:---:|:---:|:---:|
| ![Início](docs/telas/01-inicio.png) | ![Agenda](docs/telas/02-agenda.png) | ![Companhia](docs/telas/03-companhia.png) |
| Os lembretes de agora, com **"Já fiz"** / **"Agora não"** e o botão de **Emergência** sempre à mão. | A agenda do dia e o cadastro de compromissos. | A saída acompanhada: quem acompanha, o destino e o tempo. |

| Meu perfil | Emergência |
|:---:|:---:|
| ![Perfil](docs/telas/04-perfil.png) | ![Emergência](docs/telas/05-emergencia.png) |
| Tamanho da letra, alto contraste, voz, som e o resumo da semana. | A rede de confiança **na ordem de acionamento**, com ligar e mandar mensagem. |

## 🧩 Arquitetura

```
vivamais/
├── api/      API REST — Java 17 + Spring Boot (pacote br.edu.uninassau.vivamais)
├── app/      Aplicativo — React Native / Expo SDK 51
└── banco/    Banco de dados — PostgreSQL 16, esquema "vivamais", migrações Flyway V1–V6
```

| Camada | Tecnologia | Porta padrão | Detalhes |
|--------|-----------|:---:|---|
| [`api`](api/)   | Java 17 · Spring Boot 3.3 · Hibernate · Flyway | `8090` | [api/README.md](api/README.md) |
| [`app`](app/)   | React Native · Expo SDK 51 · Nunito | `8081` (web) | [app/README.md](app/README.md) |
| [`banco`](banco/) | PostgreSQL 16 · esquema `vivamais` | `5432` | [banco/README.md](banco/README.md) |

**Um ponto de arquitetura que vale a apresentação:** as regras sensíveis (consentimento de
localização, uma saída por vez, retenção das posições) vivem **no banco**, em gatilhos e
restrições — não espalhadas pelo código Java. Uma rota nova criada amanhã não consegue furar a
regra do consentimento, porque não é o back-end que a guarda. A API apenas **traduz** cada
violação numa frase que o idoso entende (padrão `ProblemDetail`, RFC 7807).

## 🚀 Como rodar

**Pré-requisitos:** Java 17+, Maven, Node.js 18+ e PostgreSQL 16.

### 1. Banco
```bash
createdb vivamais
# Opção A: a própria API cria o esquema (Flyway) ao subir — pode pular para o passo 2.
# Opção B: montar pelo SQL direto:
psql -d vivamais -v ON_ERROR_STOP=1 -f banco/banco/aplicar.sql
```

### 2. API (`api/`)
```bash
cd api
mvn package

# Linux/macOS:
BANCO_URL=jdbc:postgresql://localhost:5432/vivamais \
BANCO_USUARIO=postgres BANCO_SENHA=postgres \
java -jar target/vivamais-api-1.0.0.jar
```
```powershell
# Windows (PowerShell):
$env:BANCO_URL="jdbc:postgresql://localhost:5432/vivamais"
$env:BANCO_USUARIO="postgres"; $env:BANCO_SENHA="postgres"
java -jar target/vivamais-api-1.0.0.jar
```
A API sobe em **http://localhost:8090**. Se o banco já foi montado pelo `aplicar.sql`,
suba com `FLYWAY_ATIVO=false`.

### 3. App (`app/`)
```bash
cd app
npm install
cp .env.example .env     # ajuste EXPO_PUBLIC_API para o IP da máquina na rede
npm start                # celular (Expo Go) · ou: npm run web
```
> Sem configurar nada, o app funciona em **modo demonstração** (dados no próprio aparelho) —
> dá para apresentar sem servidor. Para falar com a API, use o **IP da máquina na rede**, não
> `localhost`.

## 👥 Contas de demonstração

Identificadores fixos, para o app e os exemplos apontarem sempre para os mesmos dados:

| Persona | Conta | Cenário |
|---|---|---|
| **Maria, 70** | `11111111-1111-4111-8111-111111111111` | Rotina completa: remédios, agenda, trajeto em curso e uma emergência na semana. |
| **João, 65** | `22222222-2222-4222-8222-222222222222` | **Não** consentiu localização — demonstra a regra do Modo Companhia. |
| **Carlos, 62** | `33333333-3333-4333-8333-333333333333` | Uso leve, com um consentimento revogado no histórico. |

## ♿ Acessibilidade e identidade

- **Nunito** em corpo grande (18pt é o normal; o titular pode dobrar em *Meu perfil*).
- **Cor nunca sozinha:** todo estado tem cor, ícone **e** palavra. O vermelho é exclusivo da emergência.
- **Alvo de toque de 68px** (acima dos 44 recomendados), para a mão que treme.
- Cores da marca: azul `#123B6D` + âmbar `#D97A1E`.

## 📄 Licença

Distribuído sob a licença **MIT** — veja [LICENSE](LICENSE).

---

<div align="center">
<sub>Projeto acadêmico — MVP Silver Economy · UNINASSAU Aracaju · 2026</sub>
</div>
