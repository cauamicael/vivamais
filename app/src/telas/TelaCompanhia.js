import { useState, useEffect, useCallback } from 'react'
import { View, Text, TextInput, ScrollView, StyleSheet, ActivityIndicator, Pressable } from 'react-native'

import Botao from '../componentes/Botao'
import Aviso from '../componentes/Aviso'
import { Cartao, TituloCartao } from '../componentes/Cartao'
import { cores, texto, fontes, espaco, forma } from '../visual/tema'
import {
  buscarCompanhia, iniciarTrajeto, encerrarTrajeto, buscarContatosDeEmergencia,
} from '../servicos/api'

/**
 * Modo Companhia: alguém de confiança acompanha a saída.
 *
 * O acompanhamento é sempre iniciado e encerrado pela própria pessoa — nunca
 * liga sozinho. E, se faltar a autorização de localização, quem recusa é o
 * servidor, com uma frase pronta que esta tela apenas exibe. É o caso em que
 * uma regra de privacidade do banco chega inteira até o usuário.
 */
export default function TelaCompanhia() {
  const [emCurso, setEmCurso] = useState(undefined)   // undefined = carregando
  const [contatos, setContatos] = useState([])
  const [destino, setDestino] = useState('')
  const [previsao, setPrevisao] = useState('30')
  const [escolhido, setEscolhido] = useState(null)
  const [erro, setErro] = useState('')
  const [ocupado, setOcupado] = useState(false)

  const carregar = useCallback(async () => {
    try {
      const [trajeto, lista] = await Promise.all([
        buscarCompanhia(),
        buscarContatosDeEmergencia(),
      ])
      setEmCurso(trajeto)
      setContatos(lista)
      const acompanhantes = lista.filter((c) => c.acompanhaTrajeto)
      setEscolhido((atual) => atual || (acompanhantes[0] || lista[0] || {}).id || null)
      setErro('')
    } catch (e) {
      setErro(e.message)
      setEmCurso(null)
    }
  }, [])

  useEffect(() => { carregar() }, [carregar])

  async function comecar() {
    if (destino.trim().length < 2) {
      setErro('Escreva para onde você vai.')
      return
    }
    setErro(''); setOcupado(true)
    try {
      await iniciarTrajeto({
        destino: destino.trim(),
        contatoId: escolhido,
        previsaoMinutos: Number(previsao) || 30,
      })
      setDestino('')
      await carregar()
    } catch (e) {
      setErro(e.message)
    } finally {
      setOcupado(false)
    }
  }

  async function cheguei() {
    setOcupado(true)
    try {
      await encerrarTrajeto(emCurso.trajetoId)
      await carregar()
    } catch (e) {
      setErro(e.message)
    } finally {
      setOcupado(false)
    }
  }

  if (emCurso === undefined) {
    return <ActivityIndicator size="large" color={cores.base} style={{ marginTop: espaco.amplo }} />
  }

  return (
    <ScrollView style={estilos.tela} contentContainerStyle={estilos.conteudo}
                keyboardShouldPersistTaps="handled">
      <Aviso tipo="erro" texto={erro} />

      {emCurso ? (
        <>
          <Cartao faixa={cores.confirmado} destaque>
            <Text style={estilos.etiqueta}>Saída em andamento</Text>
            <TituloCartao>{emCurso.destino}</TituloCartao>
            <Text style={estilos.linha}>
              Acompanhando: {emCurso.contatoNome || 'ninguém definido'}
            </Text>
            <Text style={estilos.linha}>
              Há {emCurso.minutosEmCurso ?? 0} minutos
              {emCurso.previsaoMinutos ? ` · previsto ${emCurso.previsaoMinutos} min` : ''}
            </Text>
            {emCurso.passouDoPrevisto ? (
              <Aviso
                tipo="informacao"
                texto="Você já passou do tempo previsto. Se estiver tudo bem, avise quem acompanha."
              />
            ) : null}

            <View style={estilos.acoes}>
              <Botao
                titulo={ocupado ? 'Encerrando…' : 'Cheguei bem'}
                icone="🏁"
                aoTocar={cheguei}
                desabilitado={ocupado}
                descricao="Encerrar o acompanhamento, cheguei ao destino"
              />
            </View>
          </Cartao>

          <Text style={estilos.explicacao}>
            Enquanto a saída estiver aberta, sua localização fica disponível para a pessoa que
            acompanha. Ao tocar em "Cheguei bem", o envio para imediatamente.
          </Text>
        </>
      ) : (
        <>
          <Text style={estilos.titulo}>Vai sair de casa?</Text>
          <Text style={estilos.explicacao}>
            Avise alguém de confiança. Enquanto você estiver no caminho, essa pessoa pode
            acompanhar. Você encerra quando chegar.
          </Text>

          <Text style={estilos.rotulo}>Para onde você vai?</Text>
          <TextInput
            style={estilos.campo}
            value={destino}
            onChangeText={(t) => { setDestino(t); setErro('') }}
            placeholder="Ex.: Posto de saúde"
            placeholderTextColor={cores.textoFraco}
            accessibilityLabel="Destino da saída"
            maxLength={120}
          />

          <Text style={estilos.rotulo}>Quanto tempo deve levar?</Text>
          <View style={estilos.opcoes}>
            {['15', '30', '60', '120'].map((minutos) => {
              const ativo = previsao === minutos
              return (
                <Pressable
                  key={minutos}
                  onPress={() => setPrevisao(minutos)}
                  accessibilityRole="radio"
                  accessibilityState={{ selected: ativo }}
                  accessibilityLabel={`${minutos} minutos`}
                  style={[estilos.opcao, ativo && estilos.opcaoAtiva]}
                >
                  <Text style={[estilos.opcaoTexto, ativo && estilos.opcaoTextoAtivo]}>
                    {minutos} min
                  </Text>
                </Pressable>
              )
            })}
          </View>

          <Text style={estilos.rotulo}>Quem acompanha?</Text>
          <View style={estilos.opcoes}>
            {contatos.map((c) => {
              const ativo = escolhido === c.id
              return (
                <Pressable
                  key={c.id}
                  onPress={() => setEscolhido(c.id)}
                  accessibilityRole="radio"
                  accessibilityState={{ selected: ativo }}
                  accessibilityLabel={c.nome}
                  style={[estilos.opcao, ativo && estilos.opcaoAtiva]}
                >
                  <Text style={[estilos.opcaoTexto, ativo && estilos.opcaoTextoAtivo]}>
                    {c.nome}
                  </Text>
                </Pressable>
              )
            })}
          </View>

          <Botao
            titulo={ocupado ? 'Começando…' : 'Começar a saída'}
            icone="🚶"
            largura="total"
            aoTocar={comecar}
            desabilitado={ocupado}
          />
        </>
      )}
    </ScrollView>
  )
}

const estilos = StyleSheet.create({
  tela: { flex: 1, backgroundColor: cores.fundo },
  conteudo: { padding: espaco.largo, paddingBottom: espaco.amplo },
  titulo: {
    fontSize: texto.titulo,
    fontFamily: fontes.preta,
    color: cores.baseEscura,
    marginBottom: espaco.curto,
  },
  explicacao: {
    fontSize: texto.apoio,
    fontFamily: fontes.regular,
    color: cores.textoFraco,
    lineHeight: texto.apoio * 1.45,
    marginBottom: espaco.largo,
  },
  etiqueta: {
    fontSize: texto.etiqueta,
    fontFamily: fontes.forte,
    color: cores.confirmado,
    textTransform: 'uppercase',
    letterSpacing: 0.5,
    marginBottom: espaco.mini,
  },
  linha: {
    fontSize: texto.apoio,
    fontFamily: fontes.media,
    color: cores.texto,
    marginTop: espaco.mini,
  },
  rotulo: {
    fontSize: texto.apoio,
    fontFamily: fontes.forte,
    color: cores.baseEscura,
    marginBottom: espaco.mini,
  },
  campo: {
    borderWidth: 2,
    borderColor: cores.linha,
    borderRadius: forma.raioBotao,
    backgroundColor: cores.cartao,
    paddingHorizontal: espaco.medio,
    paddingVertical: espaco.curto,
    minHeight: 64,
    fontSize: texto.corpo,
    fontFamily: fontes.media,
    color: cores.texto,
    marginBottom: espaco.medio,
  },
  opcoes: { flexDirection: 'row', flexWrap: 'wrap', gap: espaco.curto, marginBottom: espaco.medio },
  opcao: {
    borderWidth: 2,
    borderColor: cores.linha,
    borderRadius: forma.raioBotao,
    paddingVertical: espaco.curto,
    paddingHorizontal: espaco.medio,
    minHeight: 56,
    justifyContent: 'center',
    backgroundColor: cores.cartao,
  },
  opcaoAtiva: { borderColor: cores.base, backgroundColor: cores.baseClara },
  opcaoTexto: { fontSize: texto.apoio, fontFamily: fontes.media, color: cores.textoFraco },
  opcaoTextoAtivo: { color: cores.baseEscura, fontFamily: fontes.forte },
  acoes: { flexDirection: 'row', flexWrap: 'wrap', gap: espaco.curto, marginTop: espaco.medio },
})
