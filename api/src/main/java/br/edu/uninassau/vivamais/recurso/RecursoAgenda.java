package br.edu.uninassau.vivamais.recurso;

import br.edu.uninassau.vivamais.payload.AgendaPayload.ItemAgenda;
import br.edu.uninassau.vivamais.payload.AgendaPayload.NovoCompromisso;
import br.edu.uninassau.vivamais.servico.ServicoAgenda;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Agenda do titular. */
@RestController
@RequestMapping("/v1")
public class RecursoAgenda {

    private final ServicoAgenda servico;

    public RecursoAgenda(ServicoAgenda servico) {
        this.servico = servico;
    }

    /** Compromissos de um dia. Sem "data", o dia de hoje. */
    @GetMapping("/contas/{contaId}/agenda")
    public List<ItemAgenda> doDia(
            @PathVariable UUID contaId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return servico.doDia(contaId, data);
    }

    @PostMapping("/contas/{contaId}/agenda")
    @ResponseStatus(HttpStatus.CREATED)
    public ItemAgenda cadastrar(@PathVariable UUID contaId,
                                @Valid @RequestBody NovoCompromisso pedido) {
        return servico.cadastrar(contaId, pedido);
    }

    @PatchMapping("/compromissos/{compromissoId}/concluir")
    public ItemAgenda concluir(@PathVariable UUID compromissoId) {
        return servico.concluir(compromissoId);
    }

    @PatchMapping("/compromissos/{compromissoId}/reabrir")
    public ItemAgenda reabrir(@PathVariable UUID compromissoId) {
        return servico.reabrir(compromissoId);
    }

    /** Sai da agenda, permanece no histórico. */
    @DeleteMapping("/compromissos/{compromissoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@PathVariable UUID compromissoId) {
        servico.cancelar(compromissoId);
    }
}
