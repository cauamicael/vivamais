import { View, Text, StyleSheet } from 'react-native'
import { cores, texto, fontes, espaco, forma, elevacao } from '../visual/tema'

/**
 * Cartão com uma faixa de cor à esquerda. A faixa é o que permite distinguir
 * remédio, consulta e tarefa de relance — junto com o ícone e o texto, nunca
 * só pela cor.
 */
export function Cartao({ children, faixa, destaque }) {
  return (
    <View style={[estilos.cartao, destaque && estilos.destaque]}>
      {faixa ? <View style={[estilos.faixa, { backgroundColor: faixa }]} /> : null}
      <View style={estilos.interno}>{children}</View>
    </View>
  )
}

/** Linha de topo do cartão: horário grande à esquerda, selo à direita. */
export function TopoCartao({ horario, selo, corDoSelo }) {
  return (
    <View style={estilos.topo}>
      <Text style={estilos.horario}>{horario}</Text>
      {selo ? (
        <Text style={[estilos.selo, corDoSelo ? { color: corDoSelo } : null]}>{selo}</Text>
      ) : null}
    </View>
  )
}

export function TituloCartao({ children }) {
  return <Text style={estilos.titulo}>{children}</Text>
}

export function ApoioCartao({ children }) {
  if (!children) return null
  return <Text style={estilos.apoio}>{children}</Text>
}

const estilos = StyleSheet.create({
  cartao: {
    flexDirection: 'row',
    backgroundColor: cores.cartao,
    borderRadius: forma.raio,
    borderWidth: 1,
    borderColor: cores.linha,
    marginBottom: espaco.medio,
    overflow: 'hidden',
    ...elevacao,
  },
  destaque: { borderColor: cores.confirmado, backgroundColor: cores.confirmadoClaro },
  faixa: { width: 8 },
  interno: { flex: 1, padding: espaco.largo, minWidth: 0 },
  topo: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: espaco.curto,
    gap: espaco.curto,
  },
  horario: { fontSize: texto.secao, fontFamily: fontes.preta, color: cores.base },
  selo: { fontSize: texto.apoio, fontFamily: fontes.forte, color: cores.confirmado },
  titulo: { fontSize: texto.corpo + 2, fontFamily: fontes.forte, color: cores.texto },
  apoio: {
    fontSize: texto.apoio,
    fontFamily: fontes.regular,
    color: cores.textoFraco,
    marginTop: espaco.mini,
  },
})
