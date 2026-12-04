package br.edu.uninassau.vivamais.recurso;

import br.edu.uninassau.vivamais.payload.CompanhiaPayload.Acompanhamento;
import br.edu.uninassau.vivamais.payload.CompanhiaPayload.IniciarTrajeto;
import br.edu.uninassau.vivamais.payload.CompanhiaPayload.NovaPosicao;
import br.edu.uninassau.vivamais.payload.CompanhiaPayload.TrajetoResumo;
import br.edu.uninassau.vivamais.servico.ServicoCompanhia;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Modo Companhia.
 *
 * Iniciar um trajeto sem consentimento de localização responde 409 com a
 * mensagem pronta para a tela — a recusa vem do banco, e não de uma
 * verificação que alguém poderia esquecer de repetir numa rota nova.
 */
@RestController
@RequestMapping("/v1")
public class RecursoCompanhia {

    private final ServicoCompanhia servico;

    public RecursoCompanhia(ServicoCompanhia servico) {
        this.servico = servico;
    }

    @PostMapping("/contas/{contaId}/trajetos")
    @ResponseStatus(HttpStatus.CREATED)
    public TrajetoResumo iniciar(@PathVariable UUID contaId,
                                 @Valid @RequestBody IniciarTrajeto pedido) {
        return servico.iniciar(contaId, pedido);
    }

    @PostMapping("/trajetos/{trajetoId}/posicoes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void posicao(@PathVariable UUID trajetoId,
                        @Valid @RequestBody NovaPosicao posicao) {
        servico.registrarPosicao(trajetoId, posicao);
    }

    @PatchMapping("/trajetos/{trajetoId}/encerrar")
    public TrajetoResumo encerrar(@PathVariable UUID trajetoId) {
        return servico.encerrar(trajetoId);
    }

    @PatchMapping("/trajetos/{trajetoId}/interromper")
    public TrajetoResumo interromper(@PathVariable UUID trajetoId) {
        return servico.interromper(trajetoId);
    }

    /** O acompanhamento em curso. 204 quando o titular não está em trajeto. */
    @GetMapping("/contas/{contaId}/companhia")
    public ResponseEntity<Acompanhamento> emCurso(@PathVariable UUID contaId) {
        return servico.emCurso(contaId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/contas/{contaId}/trajetos")
    public List<TrajetoResumo> historico(@PathVariable UUID contaId) {
        return servico.historico(contaId);
    }
}
