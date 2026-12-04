import { Pressable, Text, StyleSheet, View } from 'react-native'
import { cores, texto, fontes, espaco, forma } from '../visual/tema'

/**
 * Botão do VIVA+.
 *
 * Três pesos, e a cor nunca carrega sozinha o significado: o botão de
 * emergência é vermelho E tem borda grossa E diz "Emergência".
 */
export default function Botao({
  titulo,
  aoTocar,
  peso = 'principal',   // principal | contorno | emergencia
  icone,
  desabilitado,
  descricao,
  largura,
}) {
  const estilos = variantes[peso] || variantes.principal

  return (
    <Pressable
      onPress={aoTocar}
      disabled={desabilitado}
      accessibilityRole="button"
      accessibilityLabel={descricao || titulo}
      accessibilityState={{ disabled: !!desabilitado }}
      style={({ pressed }) => [
        base.botao,
        estilos.botao,
        largura === 'total' && base.total,
        desabilitado && base.desabilitado,
        pressed && !desabilitado && base.pressionado,
      ]}
    >
      <View style={base.conteudo}>
        {icone ? <Text style={[base.icone, estilos.texto]}>{icone}</Text> : null}
        <Text style={[base.texto, estilos.texto]} numberOfLines={2}>
          {titulo}
        </Text>
      </View>
    </Pressable>
  )
}

const base = StyleSheet.create({
  botao: {
    minHeight: forma.alvoMinimo,
    paddingVertical: espaco.medio,
    paddingHorizontal: espaco.largo,
    borderRadius: forma.raioBotao,
    alignItems: 'center',
    justifyContent: 'center',
  },
  total: { alignSelf: 'stretch' },
  conteudo: { flexDirection: 'row', alignItems: 'center', gap: espaco.curto },
  texto: { fontSize: texto.corpo, fontFamily: fontes.forte, textAlign: 'center' },
  icone: { fontSize: texto.secao },
  pressionado: { opacity: 0.82, transform: [{ scale: 0.99 }] },
  desabilitado: { opacity: 0.45 },
})

const variantes = {
  principal: StyleSheet.create({
    botao: { backgroundColor: cores.acao },
    texto: { color: '#FFFFFF' },
  }),
  contorno: StyleSheet.create({
    botao: { backgroundColor: cores.cartao, borderWidth: 2, borderColor: cores.base },
    texto: { color: cores.base },
  }),
  emergencia: StyleSheet.create({
    botao: { backgroundColor: cores.emergencia, borderWidth: 3, borderColor: '#7F1710' },
    texto: { color: '#FFFFFF', fontSize: texto.secao },
  }),
}
