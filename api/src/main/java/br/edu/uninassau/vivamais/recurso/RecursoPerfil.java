package br.edu.uninassau.vivamais.recurso;

import br.edu.uninassau.vivamais.dominio.tipo.FinalidadeDado;
import br.edu.uninassau.vivamais.payload.PerfilPayload.Acessibilidade;
import br.edu.uninassau.vivamais.payload.PerfilPayload.AjusteAcessibilidade;
import br.edu.uninassau.vivamais.payload.PerfilPayload.ConsentimentoItem;
import br.edu.uninassau.vivamais.payload.PerfilPayload.PedidoConsentimento;
import br.edu.uninassau.vivamais.payload.PerfilPayload.Perfil;
import br.edu.uninassau.vivamais.payload.ResumoPayload;
import br.edu.uninassau.vivamais.servico.ServicoPerfil;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** Meu perfil: acessibilidade, consentimentos e o resumo da semana. */
@RestController
@RequestMapping("/v1/contas/{contaId}")
public class RecursoPerfil {

    private final ServicoPerfil servico;

    public RecursoPerfil(ServicoPerfil servico) {
        this.servico = servico;
    }

    @GetMapping("/perfil")
    public Perfil perfil(@PathVariable UUID contaId) {
        return servico.ver(contaId);
    }

    @PutMapping("/acessibilidade")
    public Acessibilidade acessibilidade(@PathVariable UUID contaId,
                                         @Valid @RequestBody AjusteAcessibilidade pedido) {
        return servico.ajustarAcessibilidade(contaId, pedido);
    }

    @PostMapping("/consentimentos")
    @ResponseStatus(HttpStatus.CREATED)
    public ConsentimentoItem conceder(@PathVariable UUID contaId,
                                      @Valid @RequestBody PedidoConsentimento pedido) {
        return servico.conceder(contaId, pedido);
    }

    @DeleteMapping("/consentimentos/{finalidade}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revogar(@PathVariable UUID contaId, @PathVariable FinalidadeDado finalidade) {
        servico.revogar(contaId, finalidade);
    }

    @GetMapping("/resumo-semana")
    public ResumoPayload resumo(@PathVariable UUID contaId) {
        return servico.resumoDaSemana(contaId);
    }
}
