import { useState, useEffect, useCallback } from 'react'
import { View, Text, ScrollView, StyleSheet, ActivityIndicator, Linking } from 'react-native'

import Botao from '../componentes/Botao'
import Aviso from '../componentes/Aviso'
import { Cartao, TituloCartao, ApoioCartao } from '../componentes/Cartao'
import { cores, texto, fontes, espaco, forma } from '../visual/tema'
import { buscarContatosDeEmergencia, acionarEmergencia } from '../servicos/api'

/**
 * Emergência.
 *
 * Duas decisões de produto moram nesta tela. A primeira: não existe diálogo
 * de confirmação. Um "tem certeza?" entre a pessoa e o socorro é tempo
 * perdido no pior momento possível — o registro do acionamento é o que
 * permite desfazer um engano depois, não um pop-up antes.
 *
 * A segunda: o telefone aparece escrito e grande. Em muitos aparelhos a
 * ligação direta pode não funcionar; o número legível sempre funciona.
 */
export default function TelaEmergencia() {
  const [contatos, setContatos] = useState(null)
  const [erro, setErro] = useState('')
  const [registrado, setRegistrado] = useState('')
  const [emAcao, setEmAcao] = useState(null)

  const carregar = useCallback(async () => {
    try {
      setContatos(await buscarContatosDeEmergencia())
      setErro('')
    } catch (e) {
      setErro(e.message)
      setContatos([])
    }
  }, [])

  useEffect(() => { carregar() }, [carregar])

  async function chamar(contato, tipo) {
    setEmAcao(`${contato.id}-${tipo}`)
    try {
      const resposta = await acionarEmergencia({
        tipo,
        contatoId: contato.id,
        observacao: 'Acionado pelo aplicativo',
      })
      setRegistrado(
        `Pedido de ajuda registrado para ${resposta.contatoNome || contato.nome}. ` +
        `Se ninguém atender, ligue 192 (SAMU).`
      )
      // A ligação é tentada depois do registro: se o aparelho não permitir,
      // o pedido já está guardado e a família pode ser avisada de outro jeito.
      const esquema = tipo === 'LIGACAO' ? 'tel' : 'sms'
      Linking.openURL(`${esquema}:${contato.telefone}`).catch(() => {})
    } catch (e) {
      setErro(e.message)
    } finally {
      setEmAcao(null)
    }
  }

  return (
    <ScrollView style={estilos.tela} contentContainerStyle={estilos.conteudo}>
      <View style={estilos.chamada}>
        <Text style={estilos.chamadaTitulo}>Precisa de ajuda agora?</Text>
        <Text style={estilos.chamadaTexto}>
          Toque no nome de quem você quer chamar. Em caso de risco de vida, ligue para o
          SAMU no 192.
        </Text>
      </View>

      <Aviso tipo="erro" texto={erro} />
      <Aviso tipo="sucesso" texto={registrado} />

      {contatos === null ? (
        <ActivityIndicator size="large" color={cores.emergencia} style={{ marginTop: espaco.largo }} />
      ) : contatos.length === 0 ? (
        <Aviso
          tipo="informacao"
          texto="Você ainda não cadastrou ninguém de confiança. Vá em Meu perfil e acrescente pelo menos uma pessoa."
        />
      ) : (
        contatos.map((c) => (
          <Cartao key={c.id} faixa={cores.emergencia}>
            <Text style={estilos.ordem}>
              {c.ordem}º a ser chamado{c.parentesco ? ` · ${c.parentesco}` : ''}
            </Text>
            <TituloCartao>{c.nome}</TituloCartao>
            <Text style={estilos.telefone} selectable>
              {formatarTelefone(c.telefone)}
            </Text>
            <ApoioCartao>
              {c.acompanhaTrajeto ? 'Também acompanha suas saídas' : null}
            </ApoioCartao>

            <View style={estilos.acoes}>
              <Botao
                titulo="Ligar"
                icone="📞"
                peso="emergencia"
                aoTocar={() => chamar(c, 'LIGACAO')}
                desabilitado={emAcao === `${c.id}-LIGACAO`}
                descricao={`Ligar para ${c.nome}`}
              />
              <Botao
                titulo="Mandar mensagem"
                peso="contorno"
                aoTocar={() => chamar(c, 'MENSAGEM')}
                desabilitado={emAcao === `${c.id}-MENSAGEM`}
                descricao={`Mandar mensagem para ${c.nome}`}
              />
            </View>
          </Cartao>
        ))
      )}

      <View style={estilos.samu}>
        <Text style={estilos.samuTitulo}>SAMU</Text>
        <Text style={estilos.samuNumero} selectable>192</Text>
        <Botao
          titulo="Ligar para o SAMU"
          icone="🚑"
          peso="emergencia"
          largura="total"
          aoTocar={() => Linking.openURL('tel:192').catch(() => {})}
          descricao="Ligar para o SAMU, 192"
        />
      </View>
    </ScrollView>
  )
}

function formatarTelefone(numero) {
  if (!numero) return ''
  const d = String(numero).replace(/\D/g, '')
  if (d.length === 11) return `(${d.slice(0, 2)}) ${d.slice(2, 7)}-${d.slice(7)}`
  if (d.length === 10) return `(${d.slice(0, 2)}) ${d.slice(2, 6)}-${d.slice(6)}`
  return numero
}

const estilos = StyleSheet.create({
  tela: { flex: 1, backgroundColor: cores.fundo },
  conteudo: { padding: espaco.largo, paddingBottom: espaco.amplo },
  chamada: {
    backgroundColor: cores.emergenciaClara,
    borderWidth: 2,
    borderColor: cores.emergencia,
    borderRadius: forma.raio,
    padding: espaco.largo,
    marginBottom: espaco.largo,
  },
  chamadaTitulo: {
    fontSize: texto.secao,
    fontFamily: fontes.preta,
    color: '#7F1710',
    marginBottom: espaco.curto,
  },
  chamadaTexto: {
    fontSize: texto.apoio,
    fontFamily: fontes.regular,
    color: '#7F1710',
    lineHeight: texto.apoio * 1.45,
  },
  ordem: {
    fontSize: texto.etiqueta,
    fontFamily: fontes.forte,
    color: cores.textoFraco,
    textTransform: 'uppercase',
    letterSpacing: 0.5,
    marginBottom: espaco.mini,
  },
  telefone: {
    fontSize: texto.secao,
    fontFamily: fontes.forte,
    color: cores.baseEscura,
    marginTop: espaco.mini,
  },
  acoes: { flexDirection: 'row', flexWrap: 'wrap', gap: espaco.curto, marginTop: espaco.medio },
  samu: {
    marginTop: espaco.medio,
    padding: espaco.largo,
    backgroundColor: cores.cartao,
    borderRadius: forma.raio,
    borderWidth: 1,
    borderColor: cores.linha,
    alignItems: 'center',
  },
  samuTitulo: { fontSize: texto.apoio, fontFamily: fontes.forte, color: cores.textoFraco },
  samuNumero: {
    fontSize: texto.gigante,
    fontFamily: fontes.preta,
    color: cores.emergencia,
    marginBottom: espaco.medio,
  },
})
