import { useState, useEffect, useCallback } from 'react'
import { View, Text, ScrollView, StyleSheet, ActivityIndicator, Pressable, Switch } from 'react-native'

import Botao from '../componentes/Botao'
import Aviso from '../componentes/Aviso'
import { Cartao, TituloCartao } from '../componentes/Cartao'
import { cores, texto, fontes, espaco, forma } from '../visual/tema'
import { buscarPerfil, salvarAcessibilidade, buscarResumoDaSemana } from '../servicos/api'

const ESCALAS = [
  { valor: 1.0, rotulo: 'Normal' },
  { valor: 1.2, rotulo: 'Maior' },
  { valor: 1.5, rotulo: 'Grande' },
  { valor: 1.8, rotulo: 'Bem grande' },
  { valor: 2.0, rotulo: 'Máximo' },
]

const FINALIDADES = {
  LOCALIZACAO: 'Usar minha localização no Modo Companhia',
  NOTIFICACAO: 'Me avisar por notificação',
  COMPARTILHAMENTO_CONTATOS: 'Compartilhar meus dados com quem eu autorizar',
}

/**
 * Meu perfil: tamanho da letra, contraste, avisos — e o que foi autorizado.
 *
 * Os consentimentos aparecem em linguagem comum, não em jargão jurídico, e
 * cada um mostra se está valendo. Quem autoriza precisa entender o que
 * autorizou, e precisar enxergar isso depois.
 */
export default function TelaPerfil() {
  const [perfil, setPerfil] = useState(null)
  const [resumo, setResumo] = useState(null)
  const [erro, setErro] = useState('')
  const [salvo, setSalvo] = useState('')
  const [salvando, setSalvando] = useState(false)

  const [escala, setEscala] = useState(1.0)
  const [contraste, setContraste] = useState(false)
  const [voz, setVoz] = useState(false)
  const [som, setSom] = useState(true)
  const [vibracao, setVibracao] = useState(true)

  const carregar = useCallback(async () => {
    try {
      const [p, r] = await Promise.all([buscarPerfil(), buscarResumoDaSemana()])
      setPerfil(p)
      setResumo(r)
      const a = p.acessibilidade || {}
      setEscala(Number(a.escalaTexto) || 1.0)
      setContraste(!!a.altoContraste)
      setVoz(!!a.leituraEmVoz)
      setSom(a.avisoSonoro !== false)
      setVibracao(a.avisoVibracao !== false)
      setErro('')
    } catch (e) {
      setErro(e.message)
    }
  }, [])

  useEffect(() => { carregar() }, [carregar])

  async function salvar() {
    setSalvando(true); setSalvo('')
    try {
      await salvarAcessibilidade({
        escalaTexto: escala,
        altoContraste: contraste,
        leituraEmVoz: voz,
        avisoSonoro: som,
        avisoVibracao: vibracao,
      })
      setSalvo('Preferências salvas.')
      setErro('')
    } catch (e) {
      setErro(e.message)
    } finally {
      setSalvando(false)
    }
  }

  if (!perfil) {
    return erro
      ? <View style={estilos.conteudo}><Aviso tipo="erro" texto={erro} /></View>
      : <ActivityIndicator size="large" color={cores.base} style={{ marginTop: espaco.amplo }} />
  }

  return (
    <ScrollView style={estilos.tela} contentContainerStyle={estilos.conteudo}>
      <Text style={estilos.nome}>{perfil.nome}</Text>

      <Aviso tipo="erro" texto={erro} />
      <Aviso tipo="sucesso" texto={salvo} />

      {resumo ? (
        <Cartao faixa={cores.base}>
          <Text style={estilos.etiqueta}>Sua semana</Text>
          <TituloCartao>
            {resumo.avisosConfirmados} de {resumo.avisosDados} lembretes confirmados
          </TituloCartao>
          <Text style={estilos.linha}>
            {resumo.compromissosCumpridos} de {resumo.compromissos} compromissos cumpridos
            {resumo.trajetos ? ` · ${resumo.trajetos} saídas acompanhadas` : ''}
          </Text>
          {resumo.avisosSemResposta > 0 ? (
            <Text style={estilos.linha}>
              {resumo.avisosSemResposta} lembretes ficaram sem resposta.
            </Text>
          ) : null}
        </Cartao>
      ) : null}

      <Text style={estilos.secao}>Tamanho da letra</Text>
      <View style={estilos.opcoes}>
        {ESCALAS.map((e) => {
          const ativo = Math.abs(escala - e.valor) < 0.01
          return (
            <Pressable
              key={e.valor}
              onPress={() => setEscala(e.valor)}
              accessibilityRole="radio"
              accessibilityState={{ selected: ativo }}
              accessibilityLabel={`Tamanho ${e.rotulo}`}
              style={[estilos.opcao, ativo && estilos.opcaoAtiva]}
            >
              <Text style={[estilos.amostra, { fontSize: texto.etiqueta * e.valor }]}>Aa</Text>
              <Text style={[estilos.opcaoTexto, ativo && estilos.opcaoTextoAtivo]}>{e.rotulo}</Text>
            </Pressable>
          )
        })}
      </View>

      <Text style={estilos.secao}>Avisos e leitura</Text>
      <Interruptor rotulo="Alto contraste" valor={contraste} aoMudar={setContraste} />
      <Interruptor rotulo="Ler os avisos em voz alta" valor={voz} aoMudar={setVoz} />
      <Interruptor rotulo="Tocar som no aviso" valor={som} aoMudar={setSom} />
      <Interruptor rotulo="Vibrar no aviso" valor={vibracao} aoMudar={setVibracao} />

      <Botao
        titulo={salvando ? 'Salvando…' : 'Salvar preferências'}
        icone="💾"
        largura="total"
        aoTocar={salvar}
        desabilitado={salvando}
      />

      <Text style={estilos.secao}>O que você autorizou</Text>
      {(perfil.consentimentos || []).map((c, i) => (
        <View key={`${c.finalidade}-${i}`} style={estilos.consentimento}>
          <Text style={estilos.marcador}>{c.vigente ? '☑️' : '⬜'}</Text>
          <View style={estilos.consentimentoTexto}>
            <Text style={estilos.consentimentoRotulo}>
              {FINALIDADES[c.finalidade] || c.finalidade}
            </Text>
            <Text style={estilos.consentimentoApoio}>
              {c.vigente ? 'Autorizado' : 'Autorização encerrada'}
            </Text>
          </View>
        </View>
      ))}

      <Text style={estilos.rodape}>
        Você pode retirar qualquer autorização quando quiser. O VIVA+ guarda apenas o necessário
        para funcionar, e a sua localização é apagada depois de alguns dias.
      </Text>
    </ScrollView>
  )
}

function Interruptor({ rotulo, valor, aoMudar }) {
  return (
    <View style={estilos.interruptor}>
      <Text style={estilos.interruptorRotulo}>{rotulo}</Text>
      <Switch
        value={valor}
        onValueChange={aoMudar}
        accessibilityLabel={rotulo}
        trackColor={{ true: cores.base, false: cores.linha }}
        thumbColor="#FFFFFF"
      />
    </View>
  )
}

const estilos = StyleSheet.create({
  tela: { flex: 1, backgroundColor: cores.fundo },
  conteudo: { padding: espaco.largo, paddingBottom: espaco.amplo },
  nome: {
    fontSize: texto.titulo,
    fontFamily: fontes.preta,
    color: cores.baseEscura,
    marginBottom: espaco.largo,
  },
  etiqueta: {
    fontSize: texto.etiqueta,
    fontFamily: fontes.forte,
    color: cores.textoFraco,
    textTransform: 'uppercase',
    letterSpacing: 0.5,
    marginBottom: espaco.mini,
  },
  linha: {
    fontSize: texto.apoio,
    fontFamily: fontes.regular,
    color: cores.textoFraco,
    marginTop: espaco.mini,
    lineHeight: texto.apoio * 1.4,
  },
  secao: {
    fontSize: texto.secao,
    fontFamily: fontes.forte,
    color: cores.baseEscura,
    marginTop: espaco.largo,
    marginBottom: espaco.medio,
  },
  opcoes: { flexDirection: 'row', flexWrap: 'wrap', gap: espaco.curto, marginBottom: espaco.curto },
  opcao: {
    alignItems: 'center',
    justifyContent: 'center',
    gap: espaco.mini,
    minWidth: 92,
    minHeight: 76,
    borderWidth: 2,
    borderColor: cores.linha,
    borderRadius: forma.raioBotao,
    backgroundColor: cores.cartao,
    paddingHorizontal: espaco.curto,
  },
  opcaoAtiva: { borderColor: cores.base, backgroundColor: cores.baseClara },
  amostra: { fontFamily: fontes.forte, color: cores.texto },
  opcaoTexto: { fontSize: texto.etiqueta, fontFamily: fontes.media, color: cores.textoFraco },
  opcaoTextoAtivo: { color: cores.baseEscura, fontFamily: fontes.forte },
  interruptor: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: espaco.medio,
    minHeight: 64,
    paddingVertical: espaco.curto,
    borderBottomWidth: 1,
    borderBottomColor: cores.linha,
  },
  interruptorRotulo: {
    flex: 1,
    minWidth: 0,
    fontSize: texto.apoio,
    fontFamily: fontes.media,
    color: cores.texto,
  },
  consentimento: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: espaco.curto,
    paddingVertical: espaco.curto,
  },
  marcador: { fontSize: texto.secao },
  consentimentoTexto: { flex: 1, minWidth: 0 },
  consentimentoRotulo: { fontSize: texto.apoio, fontFamily: fontes.media, color: cores.texto },
  consentimentoApoio: {
    fontSize: texto.etiqueta,
    fontFamily: fontes.regular,
    color: cores.textoFraco,
    marginTop: 2,
  },
  rodape: {
    marginTop: espaco.largo,
    fontSize: texto.etiqueta,
    fontFamily: fontes.regular,
    color: cores.textoFraco,
    lineHeight: texto.etiqueta * 1.5,
  },
})
