// Serviço de dados do VIVA+.
//
// Com EXPO_PUBLIC_API definida, fala com a API Spring Boot. Sem ela — ou se a
// rede falhar — o aplicativo continua funcionando com dados locais, para que a
// demonstração nunca dependa de servidor.
//
// A API devolve erros no formato ProblemDetail (RFC 7807). Quando isso
// acontece, o campo "detail" já vem escrito para o usuário, e é ele que as
// telas mostram.

const API = process.env.EXPO_PUBLIC_API
const CONTA = process.env.EXPO_PUBLIC_CONTA || '11111111-1111-4111-8111-111111111111'

export const modoLocal = () => !API

/** Erro com a mensagem pronta para a tela. */
export class FalhaDoServidor extends Error {
  constructor(mensagem, status) {
    super(mensagem)
    this.status = status
  }
}

async function chamar(caminho, opcoes = {}) {
  const resposta = await fetch(`${API}${caminho}`, {
    ...opcoes,
    headers: { 'Content-Type': 'application/json', ...(opcoes.headers || {}) },
  })

  if (resposta.status === 204) return null

  const corpo = await resposta.text()
  const dados = corpo ? JSON.parse(corpo) : null

  if (!resposta.ok) {
    // ProblemDetail: "detail" é a frase escrita para o usuário.
    const mensagem = dados?.detail || 'Não foi possível concluir agora.'
    throw new FalhaDoServidor(mensagem, resposta.status)
  }
  return dados
}

// ---------------------------------------------------------------------------
// Dados locais (modo demonstração)
// ---------------------------------------------------------------------------

const hoje = () => {
  const agora = new Date()
  const local = new Date(agora.getTime() - agora.getTimezoneOffset() * 60000)
  return local.toISOString().slice(0, 10)
}

/**
 * Monta a data e hora no formato que a API espera, COM o fuso do aparelho.
 * Sem o deslocamento, o servidor não consegue ler o instante — e "19:00" num
 * celular em Aracaju não é o mesmo instante que "19:00" em Lisboa.
 */
function instanteLocal(data, horario) {
  const [h, m] = String(horario).split(':').map(Number)
  const base = new Date(`${data || hoje()}T00:00:00`)
  base.setHours(h, m, 0, 0)

  const deslocamento = -base.getTimezoneOffset()
  const sinal = deslocamento >= 0 ? '+' : '-'
  const absoluto = Math.abs(deslocamento)
  const hh = String(Math.floor(absoluto / 60)).padStart(2, '0')
  const mm = String(absoluto % 60).padStart(2, '0')

  const semFuso = new Date(base.getTime() - base.getTimezoneOffset() * 60000)
    .toISOString()
    .slice(0, 19)

  return `${semFuso}${sinal}${hh}:${mm}`
}

let avisosLocais = [
  { ocorrenciaId: 'av1', origem: 'MEDICAMENTO', horario: '07:00', titulo: 'Losartana',
    complemento: '50 mg', situacao: 'AGENDADA' },
  { ocorrenciaId: 'av2', origem: 'MEDICAMENTO', horario: '13:00', titulo: 'Vitamina D',
    complemento: '2.000 UI', situacao: 'AGENDADA' },
  { ocorrenciaId: 'av3', origem: 'COMPROMISSO', horario: '13:30',
    titulo: 'Consulta com a cardiologista', complemento: 'Clínica São Lucas, Centro',
    situacao: 'AGENDADA', categoria: 'CONSULTA' },
]

let agendaLocal = [
  { id: 'cp1', titulo: 'Caminhada na praça', categoria: 'ATIVIDADE',
    local: 'Praça Fausto Cardoso', horario: '07:30', situacao: 'AGENDADO' },
  { id: 'cp2', titulo: 'Pagar a conta de luz', categoria: 'TAREFA',
    local: 'Lotérica do bairro', horario: '09:00', situacao: 'CONCLUIDO' },
]

const contatosLocais = [
  { id: 'ct1', nome: 'Juliana Souza Matos', telefone: '79988771001', parentesco: 'Filha',
    ordem: 1, recebeEmergencia: true, acompanhaTrajeto: true },
  { id: 'ct2', nome: 'Dona Lourdes (vizinha)', telefone: '79988771002', parentesco: 'Vizinha',
    ordem: 2, recebeEmergencia: true, acompanhaTrajeto: false },
]

let trajetoLocal = null
let proximoId = 100

// ---------------------------------------------------------------------------
// Avisos
// ---------------------------------------------------------------------------

export async function buscarAvisos() {
  if (API) {
    try {
      return await chamar(`/v1/contas/${CONTA}/avisos`)
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  return avisosLocais.filter((a) => a.situacao === 'AGENDADA' || a.situacao === 'AVISADA')
}

export async function confirmarAviso(id) {
  if (API) {
    try {
      await chamar(`/v1/avisos/${id}/confirmar`, { method: 'PATCH' })
      return
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  avisosLocais = avisosLocais.map((a) =>
    a.ocorrenciaId === id ? { ...a, situacao: 'CONFIRMADA' } : a
  )
}

export async function dispensarAviso(id) {
  if (API) {
    try {
      await chamar(`/v1/avisos/${id}/dispensar`, { method: 'PATCH' })
      return
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  avisosLocais = avisosLocais.map((a) =>
    a.ocorrenciaId === id ? { ...a, situacao: 'DISPENSADA' } : a
  )
}

// ---------------------------------------------------------------------------
// Agenda
// ---------------------------------------------------------------------------

export async function buscarAgenda(data) {
  if (API) {
    try {
      const sufixo = data ? `?data=${data}` : ''
      return await chamar(`/v1/contas/${CONTA}/agenda${sufixo}`)
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  return agendaLocal.filter((c) => c.situacao !== 'CANCELADO')
}

export async function cadastrarCompromisso({ titulo, categoria, local, data, horario,
                                             avisarAntesMinutos }) {
  const inicio = instanteLocal(data, horario)
  if (API) {
    try {
      return await chamar(`/v1/contas/${CONTA}/agenda`, {
        method: 'POST',
        body: JSON.stringify({ titulo, categoria, local, inicio, avisarAntesMinutos }),
      })
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  const novo = { id: `cp${proximoId++}`, titulo, categoria, local, horario,
                 situacao: 'AGENDADO' }
  agendaLocal = [...agendaLocal, novo].sort((a, b) => a.horario.localeCompare(b.horario))
  return novo
}

export async function concluirCompromisso(id) {
  if (API) {
    try {
      return await chamar(`/v1/compromissos/${id}/concluir`, { method: 'PATCH' })
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  agendaLocal = agendaLocal.map((c) => (c.id === id ? { ...c, situacao: 'CONCLUIDO' } : c))
  return agendaLocal.find((c) => c.id === id)
}

export async function cancelarCompromisso(id) {
  if (API) {
    try {
      await chamar(`/v1/compromissos/${id}`, { method: 'DELETE' })
      return
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  agendaLocal = agendaLocal.filter((c) => c.id !== id)
}

// ---------------------------------------------------------------------------
// Emergência
// ---------------------------------------------------------------------------

export async function buscarContatosDeEmergencia() {
  if (API) {
    try {
      return await chamar(`/v1/contas/${CONTA}/emergencia`)
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  return contatosLocais.filter((c) => c.recebeEmergencia)
}

export async function acionarEmergencia({ tipo, contatoId, observacao }) {
  if (API) {
    try {
      return await chamar(`/v1/contas/${CONTA}/emergencia`, {
        method: 'POST',
        body: JSON.stringify({ tipo, contatoId, observacao }),
      })
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  const alvo = contatosLocais.find((c) => c.id === contatoId) || contatosLocais[0]
  return { id: `em${proximoId++}`, tipo, contatoNome: alvo.nome, contatoTelefone: alvo.telefone }
}

// ---------------------------------------------------------------------------
// Modo Companhia
// ---------------------------------------------------------------------------

export async function buscarCompanhia() {
  if (API) {
    try {
      return await chamar(`/v1/contas/${CONTA}/companhia`)
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  return trajetoLocal
}

export async function iniciarTrajeto({ destino, contatoId, previsaoMinutos }) {
  if (API) {
    try {
      return await chamar(`/v1/contas/${CONTA}/trajetos`, {
        method: 'POST',
        body: JSON.stringify({ destino, contatoId, previsaoMinutos }),
      })
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  const alvo = contatosLocais.find((c) => c.id === contatoId) || contatosLocais[0]
  trajetoLocal = {
    trajetoId: `tj${proximoId++}`, destino, previsaoMinutos,
    contatoNome: alvo.nome, contatoTelefone: alvo.telefone,
    minutosEmCurso: 0, passouDoPrevisto: false,
  }
  return trajetoLocal
}

export async function encerrarTrajeto(id) {
  if (API) {
    try {
      return await chamar(`/v1/trajetos/${id}/encerrar`, { method: 'PATCH' })
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  trajetoLocal = null
  return null
}

// ---------------------------------------------------------------------------
// Perfil e acessibilidade
// ---------------------------------------------------------------------------

export async function buscarPerfil() {
  if (API) {
    try {
      return await chamar(`/v1/contas/${CONTA}/perfil`)
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  return {
    nome: 'Maria Betânia Souza',
    acessibilidade: { escalaTexto: 1.5, altoContraste: false, leituraEmVoz: true,
                      avisoSonoro: true, avisoVibracao: true },
    consentimentos: [
      { finalidade: 'LOCALIZACAO', vigente: true },
      { finalidade: 'NOTIFICACAO', vigente: true },
    ],
  }
}

export async function salvarAcessibilidade(preferencias) {
  if (API) {
    try {
      return await chamar(`/v1/contas/${CONTA}/acessibilidade`, {
        method: 'PUT',
        body: JSON.stringify(preferencias),
      })
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  return preferencias
}

export async function buscarResumoDaSemana() {
  if (API) {
    try {
      return await chamar(`/v1/contas/${CONTA}/resumo-semana`)
    } catch (e) {
      if (e instanceof FalhaDoServidor) throw e
    }
  }
  return { titular: 'Maria Betânia Souza', avisosDados: 14, avisosConfirmados: 12,
           avisosSemResposta: 2, percentualConfirmado: 85.7, compromissos: 2,
           compromissosCumpridos: 1, trajetos: 2 }
}
