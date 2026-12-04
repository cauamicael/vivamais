import { cores } from './tema'

/**
 * Como cada tipo de item aparece: ícone, palavra e cor da faixa.
 *
 * A palavra existe junto do ícone de propósito — é ela que o leitor de tela
 * anuncia, e é ela que resolve para quem não distingue as cores.
 */
const mapa = {
  CONSULTA:  { icone: '🩺', palavra: 'Consulta',  cor: cores.base },
  EXAME:     { icone: '🧪', palavra: 'Exame',     cor: cores.base },
  ATIVIDADE: { icone: '🚶', palavra: 'Atividade', cor: cores.confirmado },
  TAREFA:    { icone: '📋', palavra: 'Tarefa',    cor: cores.acao },
  SOCIAL:    { icone: '💬', palavra: 'Encontro',  cor: '#6B4EA8' },
  REMEDIO:   { icone: '💊', palavra: 'Remédio',   cor: cores.acao },
}

export function aparencia(chave) {
  return mapa[chave] || { icone: '📌', palavra: 'Compromisso', cor: cores.base };
}

/** Avisos chegam como MEDICAMENTO ou COMPROMISSO (com a categoria junto). */
export function aparenciaDoAviso(aviso) {
  if (aviso.origem === 'MEDICAMENTO') return aparencia('REMEDIO')
  return aparencia(aviso.categoria)
}

export const CATEGORIAS = ['CONSULTA', 'EXAME', 'ATIVIDADE', 'TAREFA', 'SOCIAL']
