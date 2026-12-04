import { useState, useEffect, useCallback } from 'react'
import { View, Text, ScrollView, StyleSheet, ActivityIndicator, RefreshControl } from 'react-native'
import { useSafeAreaInsets } from 'react-native-safe-area-context'
import { useFocusEffect } from '@react-navigation/native'

import Botao from '../componentes/Botao'
import Aviso from '../componentes/Aviso'
import { Cartao, TopoCartao, TituloCartao, ApoioCartao } from '../componentes/Cartao'
import { aparenciaDoAviso } from '../visual/categorias'
import { cores, texto, fontes, espaco, forma } from '../visual/tema'
import { buscarAvisos, confirmarAviso, dispensarAviso, modoLocal } from '../servicos/api'

/**
 * Tela inicial: o que precisa de atenção agora.
 *
 * Remédio e compromisso aparecem na mesma lista, em ordem de horário — é
 * assim que a pessoa enxerga o próprio dia. Abaixo dela, os caminhos para as
 * outras telas, e o botão de emergência sempre visível no rodapé.
 */
export default function TelaInicio({ navigation }) {
  const margem = useSafeAreaInsets()
  const [avisos, setAvisos] = useState(null)
  const [emAcao, setEmAcao] = useState(null)
  const [erro, setErro] = useState('')
  const [atualizando, setAtualizando] = useState(false)

  const carregar = useCallback(async () => {
    try {
      setAvisos(await buscarAvisos())
      setErro('')
    } catch (e) {
      setErro(e.message)
      setAvisos([])
    }
  }, [])

  useEffect(() => { carregar() }, [carregar])

  // Ao voltar de outra tela, a lista se atualiza: um compromisso cadastrado
  // na agenda precisa aparecer aqui sem exigir gesto nenhum.
  useFocusEffect(useCallback(() => { carregar() }, [carregar]))

  async function responder(id, acao) {
    setEmAcao(id)
    try {
      await (acao === 'confirmar' ? confirmarAviso(id) : dispensarAviso(id))
      await carregar()
    } catch (e) {
      setErro(e.message)
    } finally {
      setEmAcao(null)
    }
  }

  const pendentes = (avisos || []).length

  return (
    <View style={estilos.tela}>
      <ScrollView
        contentContainerStyle={[estilos.conteudo, { paddingBottom: espaco.amplo }]}
        refreshControl={
          <RefreshControl
            refreshing={atualizando}
            onRefresh={async () => { setAtualizando(true); await carregar(); setAtualizando(false) }}
            colors={[cores.base]}
            tintColor={cores.base}
          />
        }
      >
        <Text style={estilos.saudacao}>Bom dia!</Text>
        <Text style={estilos.resumo}>
          {avisos === null
            ? 'Vendo o seu dia…'
            : pendentes === 0
              ? 'Nada pendente por agora. Aproveite o seu dia.'
              : `Você tem ${pendentes} ${pendentes === 1 ? 'lembrete' : 'lembretes'} para hoje.`}
        </Text>

        {modoLocal() ? (
          <Aviso tipo="informacao" texto="Modo demonstração: os dados estão no próprio aparelho." />
        ) : null}
        <Aviso tipo="erro" texto={erro} />

        {avisos === null ? (
          <ActivityIndicator size="large" color={cores.base} style={{ marginTop: espaco.amplo }} />
        ) : (
          avisos.map((a) => {
            const visual = aparenciaDoAviso(a)
            const ocupado = emAcao === a.ocorrenciaId
            return (
              <Cartao key={a.ocorrenciaId} faixa={visual.cor}>
                <TopoCartao horario={a.horario} selo={`${visual.icone} ${visual.palavra}`} />
                <TituloCartao>{a.titulo}</TituloCartao>
                <ApoioCartao>{a.complemento}</ApoioCartao>

                <View style={estilos.acoes}>
                  <Botao
                    titulo={ocupado ? 'Registrando…' : 'Já fiz'}
                    icone="✔️"
                    aoTocar={() => responder(a.ocorrenciaId, 'confirmar')}
                    desabilitado={ocupado}
                    descricao={`Confirmar ${a.titulo}`}
                  />
                  <Botao
                    titulo="Agora não"
                    peso="contorno"
                    aoTocar={() => responder(a.ocorrenciaId, 'dispensar')}
                    desabilitado={ocupado}
                    descricao={`Dispensar o lembrete ${a.titulo}`}
                  />
                </View>
              </Cartao>
            )
          })
        )}

        <Text style={estilos.secao}>O que você quer fazer?</Text>
        <View style={estilos.atalhos}>
          <Atalho icone="📅" titulo="Minha agenda"
                  aoTocar={() => navigation.navigate('Agenda')} />
          <Atalho icone="🚶" titulo="Modo Companhia"
                  aoTocar={() => navigation.navigate('Companhia')} />
          <Atalho icone="⚙️" titulo="Meu perfil"
                  aoTocar={() => navigation.navigate('Perfil')} />
        </View>
      </ScrollView>

      {/* O botão de emergência não rola com a tela: em uma emergência, ele
          precisa estar onde a pessoa já sabe que ele está. */}
      <View style={[estilos.rodape, { paddingBottom: Math.max(margem.bottom, espaco.medio) }]}>
        <Botao
          titulo="Emergência"
          icone="🆘"
          peso="emergencia"
          largura="total"
          aoTocar={() => navigation.navigate('Emergencia')}
          descricao="Abrir a tela de emergência e chamar alguém de confiança"
        />
      </View>
    </View>
  )
}

function Atalho({ icone, titulo, aoTocar }) {
  return (
    <View style={estilos.atalho}>
      <Botao titulo={titulo} icone={icone} peso="contorno" largura="total" aoTocar={aoTocar} />
    </View>
  )
}

const estilos = StyleSheet.create({
  tela: { flex: 1, backgroundColor: cores.fundo },
  conteudo: { padding: espaco.largo },
  saudacao: { fontSize: texto.titulo, fontFamily: fontes.preta, color: cores.baseEscura },
  resumo: {
    fontSize: texto.corpo,
    fontFamily: fontes.regular,
    color: cores.textoFraco,
    marginTop: espaco.mini,
    marginBottom: espaco.largo,
    lineHeight: texto.corpo * 1.4,
  },
  acoes: { flexDirection: 'row', flexWrap: 'wrap', gap: espaco.curto, marginTop: espaco.medio },
  secao: {
    fontSize: texto.secao,
    fontFamily: fontes.forte,
    color: cores.baseEscura,
    marginTop: espaco.medio,
    marginBottom: espaco.medio,
  },
  atalhos: { gap: espaco.curto },
  atalho: { alignSelf: 'stretch' },
  rodape: {
    paddingHorizontal: espaco.largo,
    paddingTop: espaco.medio,
    backgroundColor: cores.cartao,
    borderTopWidth: 1,
    borderTopColor: cores.linha,
  },
})
