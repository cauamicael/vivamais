package br.edu.uninassau.vivamais.erro;

/**
 * Uma regra do produto foi contrariada (resulta em HTTP 409). Diferente de
 * um dado mal preenchido: aqui o pedido está bem formado, mas não pode ser
 * atendido no estado atual.
 */
public class RegraDoProduto extends RuntimeException {
    public RegraDoProduto(String mensagem) {
        super(mensagem);
    }
}
