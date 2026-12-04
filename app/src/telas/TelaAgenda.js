import { useState, useEffect, useCallback } from 'react'
import {
  View, Text, ScrollView, TextInput, StyleSheet, ActivityIndicator,
  KeyboardAvoidingView, Platform, Pressable,
} from 'react-native'

import Botao from '../componentes/Botao'
import Aviso from '../componentes/Aviso'
import { Cartao, TopoCartao, TituloCartao, ApoioCartao } from '../componentes/Cartao'
import { aparencia, CATEGORIAS } from '../visual/categorias'
import { cores, texto, fontes, espaco, forma } from '../visual/tema'
import {
  buscarAgenda, cadastrarCompromisso, concluirCompromisso, cancelarCompromisso,
} from '../servicos/api'

/**
 * Agenda do dia e cadastro de compromissos.
 *
 * O formulário é curto de propósito: o que fazer, de que tipo, onde e a que
 * horas. Tudo o mais tem padrão. Pedir pouco é o que faz a pessoa cadastrar
 * de verdade, em vez de desistir no meio.
 */
export default function TelaAgenda() {
  const [itens, setItens] = useState(null)
  const [erro, setErro] = useState('')
  const [sucesso, setSucesso] = useState('')
  const [formAberto, setFormAberto] = useState(false)
  const [salvando, setSalvando] = useState(false)
  const [emAcao, setEmAcao] = useState(null)

  const [titulo, setTitulo] = useState('')
  const [categoria, setCategoria] = useState('TAREFA')
  const [local, setLocal] = useState('')
  const [horario, setHorario] = useState('')
  const [avisar, setAvisar] = useState(true)

  const carregar = useCallback(async () => {
    try {
      setItens(await buscarAgenda())
      setErro('')
    } catch (e) {
      setErro(e.message)
      setItens([])
    }
  }, [])

  useEffect(() => { carregar() }, [carregar])

  function formatarHorario(valor) {
    const digitos = (valor || '').replace(/\D/g, '').slice(0, 4)
    return digitos.length <= 2 ? digitos : `${digitos.slice(0, 2)}:${digitos.slice(2)}`
  }

  function limpar() {
    setTitulo(''); setLocal(''); setHorario(''); setCategoria('TAREFA'); setAvisar(true)
  }

  async function salvar() {
    if (titulo.trim().length < 2) {
      setErro('Escreva o nome do compromisso.')
      return
    }
    if (!/^([01]\d|2[0-3]):[0-5]\d$/.test(horario)) {
      setErro('Informe a hora no formato 14:30.')
      return
    }
    setErro(''); setSalvando(true)
    try {
      await cadastrarCompromisso({
        titulo: titulo.trim(),
        categoria,
        local: local.trim() || null,
        horario,
        avisarAntesMinutos: avisar ? 60 : null,
      })
      await carregar()
      limpar()
      setFormAberto(false)
      setSucesso('Compromisso salvo na sua agenda.')
    } catch (e) {
      setErro(e.message)
    } finally {
      setSalvando(false)
    }
  }

  async function concluir(id) {
    setEmAcao(id)
    try { await concluirCompromisso(id); await carregar() }
    catch (e) { setErro(e.message) }
    finally { setEmAcao(null) }
  }

  async function remover(id) {
    setEmAcao(id)
    try { await cancelarCompromisso(id); await carregar(); setSucesso('Compromisso removido.') }
    catch (e) { setErro(e.message) }
    finally { setEmAcao(null) }
  }

  return (
    <KeyboardAvoidingView
      style={estilos.tela}
      behavior={Platform.OS === 'ios' ? 'padding' : undefined}
      keyboardVerticalOffset={Platform.OS === 'ios' ? 96 : 0}
    >
      <ScrollView contentContainerStyle={estilos.conteudo} keyboardShouldPersistTaps="handled">
        <Aviso tipo="erro" texto={erro} />
        <Aviso tipo="sucesso" texto={sucesso} />

        {itens === null ? (
          <ActivityIndicator size="large" color={cores.base} style={{ marginTop: espaco.largo }} />
        ) : itens.length === 0 ? (
          <Text style={estilos.vazio}>
            Sua agenda de hoje está livre. Use o botão abaixo para marcar algo.
          </Text>
        ) : (
          itens.map((c) => {
            const visual = aparencia(c.categoria)
            const feito = c.situacao === 'CONCLUIDO'
            const ocupado = emAcao === c.id
            return (
              <Cartao key={c.id} faixa={visual.cor} destaque={feito}>
                <TopoCartao
                  horario={c.horario}
                  selo={feito ? '✔️ Cumprido' : `${visual.icone} ${visual.palavra}`}
                  corDoSelo={feito ? cores.confirmado : cores.textoFraco}
                />
                <TituloCartao>{c.titulo}</TituloCartao>
                <ApoioCartao>{c.local}</ApoioCartao>

                <View style={estilos.acoes}>
                  {!feito && (
                    <Botao
                      titulo={ocupado ? 'Registrando…' : 'Já fiz'}
                      icone="✔️"
                      aoTocar={() => concluir(c.id)}
                      desabilitado={ocupado}
                      descricao={`Marcar ${c.titulo} como cumprido`}
                    />
                  )}
                  <Botao
                    titulo="Remover"
                    peso="contorno"
                    aoTocar={() => remover(c.id)}
                    desabilitado={ocupado}
                    descricao={`Remover ${c.titulo} da agenda`}
                  />
                </View>
              </Cartao>
            )
          })
        )}

        {formAberto ? (
          <View style={estilos.formulario}>
            <Text style={estilos.tituloForm}>Novo compromisso</Text>

            <Text style={estilos.rotulo}>O que é?</Text>
            <TextInput
              style={estilos.campo}
              value={titulo}
              onChangeText={(t) => { setTitulo(t); setErro('') }}
              placeholder="Ex.: Consulta com o Dr. Paulo"
              placeholderTextColor={cores.textoFraco}
              accessibilityLabel="Nome do compromisso"
              maxLength={120}
              autoFocus
            />

            <Text style={estilos.rotulo}>De que tipo?</Text>
            <View style={estilos.tipos}>
              {CATEGORIAS.map((chave) => {
                const v = aparencia(chave)
                const escolhido = categoria === chave
                return (
                  <Pressable
                    key={chave}
                    onPress={() => setCategoria(chave)}
                    accessibilityRole="radio"
                    accessibilityState={{ selected: escolhido }}
                    accessibilityLabel={v.palavra}
                    style={[estilos.tipo, escolhido && estilos.tipoEscolhido]}
                  >
                    <Text style={estilos.tipoIcone}>{v.icone}</Text>
                    <Text style={[estilos.tipoTexto, escolhido && estilos.tipoTextoEscolhido]}>
                      {v.palavra}
                    </Text>
                  </Pressable>
                )
              })}
            </View>

            <Text style={estilos.rotulo}>Onde? (opcional)</Text>
            <TextInput
              style={estilos.campo}
              value={local}
              onChangeText={setLocal}
              placeholder="Ex.: Clínica São Lucas"
              placeholderTextColor={cores.textoFraco}
              accessibilityLabel="Local do compromisso"
              maxLength={120}
            />

            <Text style={estilos.rotulo}>A que horas?</Text>
            <TextInput
              style={[estilos.campo, estilos.campoHora]}
              value={horario}
              onChangeText={(t) => { setHorario(formatarHorario(t)); setErro('') }}
              placeholder="14:30"
              placeholderTextColor={cores.textoFraco}
              accessibilityLabel="Horário do compromisso"
              keyboardType="number-pad"
              maxLength={5}
              onSubmitEditing={salvar}
            />

            <Pressable
              onPress={() => setAvisar(!avisar)}
              accessibilityRole="checkbox"
              accessibilityState={{ checked: avisar }}
              accessibilityLabel="Avisar uma hora antes"
              style={estilos.opcao}
            >
              <Text style={estilos.marcador}>{avisar ? '☑️' : '⬜'}</Text>
              <Text style={estilos.opcaoTexto}>Quero ser avisada uma hora antes</Text>
            </Pressable>

            <View style={estilos.acoesForm}>
              <Botao
                titulo={salvando ? 'Salvando…' : 'Salvar'}
                icone="💾"
                aoTocar={salvar}
                desabilitado={salvando}
              />
              <Botao
                titulo="Cancelar"
                peso="contorno"
                aoTocar={() => { setFormAberto(false); setErro('') }}
              />
            </View>
          </View>
        ) : (
          <Botao
            titulo="Marcar compromisso"
            icone="➕"
            largura="total"
            aoTocar={() => { setSucesso(''); setFormAberto(true) }}
          />
        )}
      </ScrollView>
    </KeyboardAvoidingView>
  )
}

const estilos = StyleSheet.create({
  tela: { flex: 1, backgroundColor: cores.fundo },
  conteudo: { padding: espaco.largo, paddingBottom: espaco.amplo },
  vazio: {
    fontSize: texto.corpo,
    fontFamily: fontes.regular,
    color: cores.textoFraco,
    lineHeight: texto.corpo * 1.4,
    marginBottom: espaco.largo,
  },
  acoes: { flexDirection: 'row', flexWrap: 'wrap', gap: espaco.curto, marginTop: espaco.medio },
  formulario: {
    backgroundColor: cores.cartao,
    borderRadius: forma.raio,
    borderWidth: 2,
    borderColor: cores.base,
    padding: espaco.largo,
  },
  tituloForm: {
    fontSize: texto.secao,
    fontFamily: fontes.preta,
    color: cores.baseEscura,
    marginBottom: espaco.medio,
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
    backgroundColor: cores.fundo,
    paddingHorizontal: espaco.medio,
    paddingVertical: espaco.curto,
    minHeight: 64,
    fontSize: texto.corpo,
    fontFamily: fontes.media,
    color: cores.texto,
    marginBottom: espaco.medio,
  },
  campoHora: { maxWidth: 170 },
  tipos: { flexDirection: 'row', flexWrap: 'wrap', gap: espaco.curto, marginBottom: espaco.medio },
  tipo: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: espaco.mini,
    borderWidth: 2,
    borderColor: cores.linha,
    borderRadius: forma.raioBotao,
    paddingVertical: espaco.curto,
    paddingHorizontal: espaco.medio,
    minHeight: 52,
    backgroundColor: cores.fundo,
  },
  tipoEscolhido: { borderColor: cores.base, backgroundColor: cores.baseClara },
  tipoIcone: { fontSize: texto.apoio },
  tipoTexto: { fontSize: texto.etiqueta, fontFamily: fontes.media, color: cores.textoFraco },
  tipoTextoEscolhido: { color: cores.baseEscura, fontFamily: fontes.forte },
  opcao: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: espaco.curto,
    minHeight: 56,
    marginBottom: espaco.curto,
  },
  marcador: { fontSize: texto.secao },
  opcaoTexto: {
    flex: 1,
    minWidth: 0,
    fontSize: texto.apoio,
    fontFamily: fontes.media,
    color: cores.texto,
  },
  acoesForm: { flexDirection: 'row', flexWrap: 'wrap', gap: espaco.curto },
})
