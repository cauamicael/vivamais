package br.edu.uninassau.vivamais.erro;

/** O recurso pedido não existe (resulta em HTTP 404). */
public class RecursoInexistente extends RuntimeException {
    public RecursoInexistente(String oQue, Object identificador) {
        super(oQue + " não encontrado: " + identificador);
    }
}
