import { View, Text, StyleSheet } from 'react-native'
import { cores, texto, fontes, espaco, forma } from '../visual/tema'

/**
 * Faixa de recado: erro, informação ou confirmação.
 *
 * Sempre com ícone e texto, para quem não distingue bem as cores. As
 * mensagens de erro vindas da API já chegam escritas para o usuário (campo
 * "detail" do ProblemDetail) e são mostradas aqui sem tradução nenhuma.
 */
export default function Aviso({ tipo = 'informacao', texto: mensagem }) {
  if (!mensagem) return null

  const visual = variantes[tipo] || variantes.informacao

  return (
    <View
      style={[estilos.caixa, { backgroundColor: visual.fundo, borderColor: visual.borda }]}
      accessibilityRole="alert"
      accessibilityLiveRegion="polite"
    >
      <Text style={estilos.icone}>{visual.icone}</Text>
      <Text style={[estilos.mensagem, { color: visual.texto }]}>{mensagem}</Text>
    </View>
  )
}

const variantes = {
  erro: {
    icone: '⚠️',
    fundo: cores.emergenciaClara,
    borda: cores.emergencia,
    texto: '#7F1710',
  },
  informacao: {
    icone: 'ℹ️',
    fundo: cores.baseClara,
    borda: cores.base,
    texto: cores.baseEscura,
  },
  sucesso: {
    icone: '✅',
    fundo: cores.confirmadoClaro,
    borda: cores.confirmado,
    texto: '#13452D',
  },
}

const estilos = StyleSheet.create({
  caixa: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: espaco.curto,
    borderWidth: 2,
    borderRadius: forma.raioBotao,
    padding: espaco.medio,
    marginBottom: espaco.medio,
  },
  icone: { fontSize: texto.corpo },
  mensagem: {
    flex: 1,
    minWidth: 0,
    fontSize: texto.apoio,
    fontFamily: fontes.media,
    lineHeight: texto.apoio * 1.45,
  },
})
