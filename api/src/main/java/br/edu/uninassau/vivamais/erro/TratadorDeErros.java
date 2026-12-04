package br.edu.uninassau.vivamais.erro;

import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Respostas de erro no formato ProblemDetail (RFC 7807): o aplicativo recebe
 * sempre o mesmo envelope, com um campo "detail" escrito em português e
 * pronto para ser mostrado ao usuário 60+.
 *
 * O ponto delicado está em {@link #integridade}: várias regras do VIVA+ são
 * garantidas por gatilhos e restrições do banco. Em vez de deixar vazar um
 * erro 500 com texto de SQL, cada violação conhecida vira uma mensagem que o
 * aplicativo pode exibir.
 */
@RestControllerAdvice
public class TratadorDeErros {

    private static final URI TIPO_REGRA     = URI.create("https://vivamais.app/erros/regra-do-produto");
    private static final URI TIPO_AUSENTE   = URI.create("https://vivamais.app/erros/recurso-inexistente");
    private static final URI TIPO_INVALIDO  = URI.create("https://vivamais.app/erros/dados-invalidos");

    @ExceptionHandler(RecursoInexistente.class)
    public ProblemDetail ausente(RecursoInexistente e) {
        return montar(HttpStatus.NOT_FOUND, "Não encontrado", e.getMessage(), TIPO_AUSENTE);
    }

    @ExceptionHandler(RegraDoProduto.class)
    public ProblemDetail regra(RegraDoProduto e) {
        return montar(HttpStatus.CONFLICT, "Operação não permitida", e.getMessage(), TIPO_REGRA);
    }

    /** Campos do corpo da requisição que não passaram na validação. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalido(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors()
         .forEach(f -> campos.put(f.getField(), f.getDefaultMessage()));

        ProblemDetail p = montar(HttpStatus.BAD_REQUEST, "Dados inválidos",
                "Confira os campos informados.", TIPO_INVALIDO);
        p.setProperty("campos", campos);
        return p;
    }

    /**
     * Corpo que o servidor não consegue ler. O caso mais comum é data e hora
     * sem o fuso: "2026-11-26T15:00" não identifica um instante, e o campo é
     * um OffsetDateTime. Sem este tratamento, o aplicativo receberia um 400
     * vazio e não teria o que mostrar ao usuário.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail ilegivel(HttpMessageNotReadableException e) {
        String texto = e.getMostSpecificCause().getMessage();
        String detalhe = (texto != null && texto.contains("OffsetDateTime"))
                ? "Data e hora devem incluir o fuso, por exemplo 2026-11-26T15:00:00-03:00."
                : "Não foi possível ler os dados enviados.";
        return montar(HttpStatus.BAD_REQUEST, "Dados inválidos", detalhe, TIPO_INVALIDO);
    }

    /** Parâmetro de rota com formato errado (um UUID inválido, por exemplo). */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail parametro(MethodArgumentTypeMismatchException e) {
        return montar(HttpStatus.BAD_REQUEST, "Dados inválidos",
                "Valor inválido para \"" + e.getName() + "\".", TIPO_INVALIDO);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail violacao(ConstraintViolationException e) {
        return montar(HttpStatus.BAD_REQUEST, "Dados inválidos", e.getMessage(), TIPO_INVALIDO);
    }

    /**
     * Regras que o banco faz valer. Traduzimos as que o produto conhece; as
     * demais continuam sendo 409, mas com a mensagem original do banco, que
     * nos gatilhos do VIVA+ já é escrita em português.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integridade(DataIntegrityViolationException e) {
        String original = causaRaiz(e);
        String detalhe = traduzir(original);
        ProblemDetail p = montar(HttpStatus.CONFLICT, "Operação não permitida", detalhe, TIPO_REGRA);
        p.setProperty("origem", "banco de dados");
        return p;
    }

    private static String traduzir(String mensagem) {
        String m = mensagem == null ? "" : mensagem;

        if (m.contains("Sem consentimento vigente de LOCALIZACAO")) {
            return "O Modo Companhia precisa da sua autorização para usar a localização. "
                 + "Ative em Meu perfil e tente de novo.";
        }
        if (m.contains("trajeto_unico_em_andamento")) {
            return "Já existe uma saída em andamento. Encerre a anterior antes de começar outra.";
        }
        if (m.contains("não está em andamento")) {
            return "Esta saída já foi encerrada e não aceita novas posições.";
        }
        if (m.contains("ordem_unica_por_conta")) {
            return "Já existe um contato nessa ordem de acionamento. Escolha outra posição.";
        }
        if (m.contains("telefone_unico_por_conta")) {
            return "Esse telefone já está cadastrado na sua lista de confiança.";
        }
        if (m.contains("telefone_br")) {
            return "Telefone inválido. Informe DDD e número, apenas os dígitos.";
        }
        if (m.contains("intervalo_divide_o_dia")) {
            return "O intervalo entre doses deve ser de 4, 6, 8, 12 ou 24 horas.";
        }
        if (m.contains("ocorrencia_sem_duplicata")) {
            return "Esse aviso já estava agendado para o mesmo horário.";
        }
        if (m.contains("conta_email_unico")) {
            return "Já existe uma conta com esse e-mail.";
        }
        // Mensagem levantada por um gatilho do VIVA+ (já em português).
        int marca = m.indexOf("ERROR: ");
        return marca >= 0 ? m.substring(marca + 7).trim() : "Não foi possível concluir a operação.";
    }

    private static String causaRaiz(Throwable e) {
        Throwable atual = e;
        String mensagem = e.getMessage();
        while (atual.getCause() != null) {
            atual = atual.getCause();
            if (atual instanceof SQLException || atual.getMessage() != null) {
                mensagem = atual.getMessage();
            }
        }
        return mensagem;
    }

    private static ProblemDetail montar(HttpStatus status, String titulo, String detalhe, URI tipo) {
        ProblemDetail p = ProblemDetail.forStatusAndDetail(status, detalhe);
        p.setTitle(titulo);
        p.setType(tipo);
        return p;
    }
}
