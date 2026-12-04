package br.edu.uninassau.vivamais.recurso;

import br.edu.uninassau.vivamais.payload.AvisoPayload;
import br.edu.uninassau.vivamais.servico.ServicoAvisos;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Lembretes de remédio e de compromisso, numa lista só. */
@RestController
@RequestMapping("/v1")
public class RecursoAvisos {

    private final ServicoAvisos servico;

    public RecursoAvisos(ServicoAvisos servico) {
        this.servico = servico;
    }

    @GetMapping("/contas/{contaId}/avisos")
    public List<AvisoPayload> proximos(@PathVariable UUID contaId) {
        return servico.proximos(contaId);
    }

    @PatchMapping("/avisos/{avisoId}/confirmar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmar(@PathVariable UUID avisoId) {
        servico.confirmar(avisoId);
    }

    @PatchMapping("/avisos/{avisoId}/dispensar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dispensar(@PathVariable UUID avisoId) {
        servico.dispensar(avisoId);
    }

    @PatchMapping("/avisos/{avisoId}/exibido")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void exibido(@PathVariable UUID avisoId) {
        servico.marcarAvisado(avisoId);
    }
}
