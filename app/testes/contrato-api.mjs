/**
 * Teste de contrato: o aplicativo contra a API real.
 *
 * Importa o PRÓPRIO src/servicos/api.js que as telas usam, em vez de repetir
 * as chamadas. Se um campo mudar de nome no servidor, quebra aqui — antes de
 * quebrar no celular de alguém.
 *
 * Uso:
 *   node testes/contrato-api.mjs
 *   API=http://192.168.0.10:8090 node testes/contrato-api.mjs
 */
import { readFile } from 'node:fs/promises'
import { fileURLToPath } from 'node:url'
import path from 'node:path'

const API = process.env.API || 'http://localhost:8090'
const CONTA_MARIA = process.env.CONTA || '11111111-1111-4111-8111-111111111111'
const CONTA_JOAO = process.env.CONTA_SEM_LOCALIZACAO || '22222222-2222-4222-8222-222222222222'

process.env.EXPO_PUBLIC_API = API
process.env.EXPO_PUBLIC_CONTA = CONTA_MARIA

// O projeto não é "type": "module" (isso quebraria o babel.config.js do
// Expo), então o serviço é lido e importado como módulo em memória.
const aqui = path.dirname(fileURLToPath(import.meta.url))
const fonte = await readFile(path.join(aqui, '..', 'src', 'servicos', 'api.js'), 'utf8')
const api = await import(
  'data:text/javascript;base64,' + Buffer.from(fonte, 'utf8').toString('base64')
)

let ok = 0
let falhas = 0

function conferir(descricao, condicao, detalhe = '') {
  if (condicao) {
    ok++
    console.log(`  ok    ${descricao}`)
  } else {
    falhas++
    console.log(`  FALHA ${descricao}${detalhe ? ` — ${detalhe}` : ''}`)
  }
}

const parte = (titulo) => console.log(`\n${titulo}`)

console.log(`API:   ${API}`)
console.log(`Conta: ${CONTA_MARIA}`)

parte('Conexão')
try {
  const r = await fetch(`${API}/`)
  const corpo = await r.json()
  conferir('a API responde', r.ok && corpo.aplicacao === 'VIVA+ API', JSON.stringify(corpo))
} catch (e) {
  conferir('a API responde', false, e.message)
}
if (falhas > 0) {
  console.log('\nSuba o banco e a API antes (ver COMO_TESTAR.md).')
  process.exit(1)
}

parte('Perfil e acessibilidade')
const perfil = await api.buscarPerfil()
conferir('o perfil traz o nome do titular', Boolean(perfil?.nome), JSON.stringify(perfil?.nome))
conferir('traz as preferências de acessibilidade', perfil?.acessibilidade != null)
conferir('traz a lista de consentimentos', Array.isArray(perfil?.consentimentos))

parte('Avisos (remédios e compromissos na mesma lista)')
const avisos = await api.buscarAvisos()
conferir('a lista de avisos chega preenchida', Array.isArray(avisos) && avisos.length > 0)
conferir('todo aviso tem horário', avisos.every((a) => Boolean(a.horario)))
conferir('todo aviso tem título', avisos.every((a) => Boolean(a.titulo)))
// Os avisos de remédio do dia podem já ter sido respondidos numa execução
// anterior — o teste altera dados de verdade. Quando existem, são conferidos;
// quando não, o teste diz isso em vez de acusar uma falha que não é do código.
const remedios = avisos.filter((a) => a.origem === 'MEDICAMENTO')
if (remedios.length > 0) {
  conferir('aviso de remédio traz nome e dose', remedios.every((a) => a.titulo && a.complemento))
} else {
  console.log('  nota  nenhum remédio pendente agora (recarregue o D1 para exercitar este trecho)')
}
conferir(
  'o id é UUID (ou seja: veio do servidor, não do modo local)',
  avisos.every((a) => /^[0-9a-f]{8}-[0-9a-f]{4}-/i.test(String(a.ocorrenciaId)))
)

const remedio = remedios[0]
if (remedio) {
  await api.confirmarAviso(remedio.ocorrenciaId)
  const depois = await api.buscarAvisos()
  conferir(
    `confirmar "${remedio.titulo}" tira o aviso da lista`,
    !depois.some((a) => a.ocorrenciaId === remedio.ocorrenciaId)
  )
}

parte('Agenda')
const antes = await api.buscarAgenda()
conferir('a agenda do dia chega como lista', Array.isArray(antes))

const novo = await api.cadastrarCompromisso({
  titulo: 'Teste de contrato',
  categoria: 'TAREFA',
  local: 'Em casa',
  horario: '23:45',
  avisarAntesMinutos: 30,
})
conferir('cadastrar devolve um id', Boolean(novo?.id))
conferir('o horário volta como HH:mm', novo?.horario === '23:45', String(novo?.horario))
conferir('nasce AGENDADO', novo?.situacao === 'AGENDADO', String(novo?.situacao))

const concluido = await api.concluirCompromisso(novo.id)
conferir('concluir devolve CONCLUIDO', concluido?.situacao === 'CONCLUIDO')

await api.cancelarCompromisso(novo.id)
const depoisDeRemover = await api.buscarAgenda()
conferir('remover tira da agenda', !depoisDeRemover.some((c) => c.id === novo.id))

parte('Emergência')
const contatos = await api.buscarContatosDeEmergencia()
conferir('há contatos de emergência', contatos.length > 0)
conferir('vêm na ordem de acionamento',
  contatos.every((c, i) => i === 0 || contatos[i - 1].ordem <= c.ordem))
conferir('todo contato tem telefone', contatos.every((c) => Boolean(c.telefone)))

const acionamento = await api.acionarEmergencia({
  tipo: 'MENSAGEM',
  contatoId: contatos[0].id,
  observacao: 'Teste de contrato',
})
conferir('o acionamento identifica quem foi chamado', Boolean(acionamento?.contatoNome))

parte('Modo Companhia e a regra de consentimento')

// Prepara a condição: a conta de prova não pode ter trajeto aberto de uma
// execução anterior, nem autorização de localização vigente. A ordem importa
// — primeiro fecha a saída, depois retira a autorização.
const historico = await (await fetch(`${API}/v1/contas/${CONTA_JOAO}/trajetos`)).json()
for (const t of historico.filter((x) => x.situacao === 'EM_ANDAMENTO')) {
  await fetch(`${API}/v1/trajetos/${t.id}/interromper`, { method: 'PATCH' })
}
await fetch(`${API}/v1/contas/${CONTA_JOAO}/consentimentos/LOCALIZACAO`, { method: 'DELETE' })

process.env.EXPO_PUBLIC_CONTA = CONTA_JOAO

// O módulo é cacheado pela URL. Como o serviço lê a conta no momento em que é
// avaliado, a segunda importação precisa de uma URL diferente — senão o teste
// continuaria falando pela conta anterior sem avisar ninguém.
const apiJoao = await import(
  'data:text/javascript;base64,' +
  Buffer.from(`${fonte}
// segunda carga
`, 'utf8').toString('base64')
)
try {
  await apiJoao.iniciarTrajeto({ destino: 'Mercado', previsaoMinutos: 20 })
  conferir('trajeto sem consentimento é recusado', false, 'o servidor deixou passar')
} catch (e) {
  conferir('trajeto sem consentimento é recusado', e.status === 409, `status ${e.status}`)
  conferir(
    'a recusa traz uma frase para o usuário',
    /localiza/i.test(e.message),
    e.message
  )
}

console.log(`\n${ok} verificações ok, ${falhas} falhas.`)
process.exit(falhas === 0 ? 0 : 1)
