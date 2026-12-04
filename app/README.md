# VIVA+ — Aplicativo (React Native / Expo)

App do **VIVA+**, para pessoas com 60 anos ou mais. Cinco telas: Início, Minha agenda,
Emergência, Modo Companhia e Meu perfil.

---

## Como rodar

```bash
npm install
npx expo start
```

Abra no celular com o **Expo Go**. Sem configuração nenhuma o app funciona em **modo
demonstração**, com dados no próprio aparelho — dá para apresentar sem servidor.

Para falar com a API:

```bash
cp .env.example .env
# EXPO_PUBLIC_API=http://SEU_IP_LOCAL:8090
# EXPO_PUBLIC_CONTA=11111111-1111-4111-8111-111111111111
```

Use o **IP da máquina na rede**, não `localhost`: o celular precisa enxergar o servidor. Em
qualquer falha de rede o app volta sozinho para os dados locais — se a tela não mudar depois de
configurar, quase sempre é o IP ou o firewall.

---

## Decisões de interface

**Pilha, não abas.** São cinco telas, e cinco abas ficam pequenas demais para o nosso público. A
tela inicial é o ponto de partida; cada caminho é um botão grande, com ícone **e** nome; o voltar
do cabeçalho é o único gesto a aprender.

**Nunito, em corpo grande.** A fonte tem terminações arredondadas e contraforma aberta, o que
ajuda a separar letras parecidas (a/o, c/e) quando o texto cresce. O corpo padrão é 18pt — o que
em outros aplicativos seria "tamanho ampliado", aqui é o normal. O titular pode subir até o dobro
em Meu perfil.

**Cor nunca sozinha.** Todo estado tem cor, ícone e palavra. Quem não distingue vermelho de verde
lê "Cumprido" e vê o ✔️. O vermelho é reservado para a emergência e não aparece em mais nada.

**Alvo de toque de 68px**, acima dos 44 recomendados: a mão que usa o VIVA+ pode tremer.

**Emergência sem "tem certeza?".** Um diálogo de confirmação entre a pessoa e o socorro é tempo
perdido no pior momento. O que permite desfazer um engano é o registro do acionamento, feito
depois — não um aviso antes. O telefone também aparece escrito e grande, porque em alguns
aparelhos a ligação automática simplesmente não funciona.

---

## Estrutura

```
vivamais-app/
├── App.js                      # navegação em pilha e carga das fontes
├── src/
│   ├── visual/
│   │   ├── tema.js             # cores, escala tipográfica, espaçamento
│   │   └── categorias.js       # ícone, palavra e cor de cada tipo de item
│   ├── componentes/
│   │   ├── Botao.js            # três pesos: principal, contorno, emergência
│   │   ├── Cartao.js           # cartão com faixa de cor
│   │   └── Aviso.js            # erro, informação e sucesso
│   ├── telas/
│   │   ├── TelaInicio.js       # o que precisa de atenção agora
│   │   ├── TelaAgenda.js       # agenda do dia e cadastro
│   │   ├── TelaEmergencia.js   # rede de confiança e SAMU
│   │   ├── TelaCompanhia.js    # saída acompanhada
│   │   └── TelaPerfil.js       # acessibilidade, consentimentos, resumo
│   └── servicos/api.js         # API real ou dados locais
└── testes/contrato-api.mjs     # teste do serviço contra a API
```

---

## Teste de contrato com a API

```bash
npm run testar-api                               # API em localhost:8090
API=http://192.168.0.10:8090 npm run testar-api  # API em outra máquina
```

Requer o banco e a API no ar. O teste importa o **próprio** `src/servicos/api.js` que as telas
usam — não uma cópia das chamadas. Se um campo mudar de nome no servidor, quebra aqui, antes de
quebrar no celular de alguém.

Duas verificações merecem atenção:

- **"o id é UUID"** — o app cai para o modo local em qualquer falha de rede, o que é ótimo na
  apresentação e péssimo num teste, porque esconde um servidor quebrado. Os ids locais são
  curtos; se essa linha falhar, nada foi testado contra o servidor de verdade.
- **"trajeto sem consentimento é recusado"** — o teste retira a autorização de localização de uma
  conta e confirma que o servidor responde 409 com uma frase que o idoso entende. É a prova de
  que a regra de privacidade atravessa as três camadas.

Última execução: **22 verificações, 0 falhas**.

---

## O que ainda não está no app

- **Notificação de verdade.** O app mostra os avisos quando está aberto; disparar com o aplicativo
  fechado exige `expo-notifications` e as permissões do sistema.
- **Envio automático de posição.** O Modo Companhia registra início e fim; a coleta contínua
  depende de `expo-location` em segundo plano — e, antes disso, da decisão do grupo sobre
  frequência e retenção.
- **Login.** O app usa a conta definida em `EXPO_PUBLIC_CONTA`. A autenticação é a próxima etapa
  natural, e a API já separa cada conta por identificador.
