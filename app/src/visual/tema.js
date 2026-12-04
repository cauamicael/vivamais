// Identidade visual do VIVA+.
//
// Azul profundo como base — a cor do cuidado institucional, de quem zela —,
// e âmbar para a ação: é o que o dedo procura. O fundo é um cinza-azulado
// claro, não branco puro, porque branco estoura em tela de celular no sol e
// cansa a vista de quem passa do dia inteiro olhando telas.
//
// Nenhuma informação é dada só por cor: todo estado tem também texto e forma.

export const cores = {
  base: '#123B6D',        // azul VIVA+ (cabeçalhos, identidade)
  baseEscura: '#0C2A4E',
  baseClara: '#E3EDF9',
  acao: '#D97A1E',        // âmbar: o botão que se toca
  acaoClara: '#FDF0E1',
  emergencia: '#B3261E',  // vermelho reservado APENAS para emergência
  emergenciaClara: '#FBE9E7',
  confirmado: '#1E6B47',
  confirmadoClaro: '#E4F2EB',
  fundo: '#F7F9FC',
  cartao: '#FFFFFF',
  texto: '#172230',
  textoFraco: '#4A5765',
  linha: '#D8E0EA',
};

// Escala tipográfica. Os tamanhos já nascem grandes: o padrão do VIVA+ é o
// "tamanho ampliado" de outros aplicativos.
export const texto = {
  gigante: 34,
  titulo: 27,
  secao: 21,
  corpo: 18,
  apoio: 16,
  etiqueta: 14,
};

export const fontes = {
  // Nunito: terminações arredondadas e contraforma aberta, que ajudam a
  // distinguir letras parecidas (a/o, c/e) em corpo grande.
  regular: 'Nunito_400Regular',
  media: 'Nunito_600SemiBold',
  forte: 'Nunito_700Bold',
  preta: 'Nunito_800ExtraBold',
};

export const espaco = {
  mini: 4,
  curto: 8,
  medio: 16,
  largo: 24,
  amplo: 32,
};

export const forma = {
  raio: 20,
  raioBotao: 16,
  // Alvo de toque mínimo. A recomendação de acessibilidade é 44pt; aqui o
  // piso é maior, porque a mão que usa o VIVA+ pode tremer.
  alvoMinimo: 68,
};

/** Sombra discreta, para separar cartão do fundo sem "flutuar". */
export const elevacao = {
  shadowColor: '#0C2A4E',
  shadowOpacity: 0.07,
  shadowRadius: 10,
  shadowOffset: { width: 0, height: 3 },
  elevation: 2,
};
