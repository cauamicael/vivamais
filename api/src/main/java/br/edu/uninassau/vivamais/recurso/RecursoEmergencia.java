package br.edu.uninassau.vivamais.recurso;

import br.edu.uninassau.vivamais.payload.ContatoPayload.Acionamento;
import br.edu.uninassau.vivamais.payload.ContatoPayload.Contato;
import br.edu.uninassau.vivamais.payload.ContatoPayload.NovoContato;
import br.edu.uninassau.vivamais.payload.ContatoPayload.PedidoAcionamento;
import br.edu.uninassau.vivamais.servico.ServicoEmergencia;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Rede de confiança e botão de emergência. */
@RestController
@RequestMapping("/v1")
public class RecursoEmergencia {

    private final ServicoEmergencia servico;

    public RecursoEmergencia(ServicoEmergencia servico) {
        this.servico = servico;
    }

    @GetMapping("/contas/{contaId}/contatos")
    public List<Contato> contatos(@PathVariable UUID contaId) {
        return servico.listar(contaId);
    }

    @PostMapping("/contas/{contaId}/contatos")
    @ResponseStatus(HttpStatus.CREATED)
    public Contato cadastrar(@PathVariable UUID contaId,
                             @Valid @RequestBody NovoContato pedido) {
        return servico.cadastrar(contaId, pedido);
    }

    @DeleteMapping("/contatos/{contatoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable UUID contatoId) {
        servico.remover(contatoId);
    }

    /** Quem será chamado, na ordem. É o que a tela de emergência mostra. */
    @GetMapping("/contas/{contaId}/emergencia")
    public List<Contato> paraEmergencia(@PathVariable UUID contaId) {
        return servico.paraEmergencia(contaId);
    }

    @PostMapping("/contas/{contaId}/emergencia")
    @ResponseStatus(HttpStatus.CREATED)
    public Acionamento acionar(@PathVariable UUID contaId,
                               @Valid @RequestBody PedidoAcionamento pedido) {
        return servico.acionar(contaId, pedido);
    }

    @GetMapping("/contas/{contaId}/emergencia/historico")
    public List<Acionamento> historico(@PathVariable UUID contaId) {
        return servico.historico(contaId);
    }
}
