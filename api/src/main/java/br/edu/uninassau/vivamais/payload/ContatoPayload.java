package br.edu.uninassau.vivamais.payload;

import br.edu.uninassau.vivamais.dominio.AcionamentoEmergencia;
import br.edu.uninassau.vivamais.dominio.ContatoConfianca;
import br.edu.uninassau.vivamais.dominio.tipo.TipoAcionamento;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.UUID;

/** Rede de confiança e botão de emergência. */
public final class ContatoPayload {

    private ContatoPayload() {}

    public record NovoContato(
            @NotBlank @Size(min = 2, max = 120) String nome,
            @NotBlank @Pattern(regexp = "[1-9][0-9]{9,10}",
                    message = "informe DDD e número, apenas dígitos") String telefone,
            @Size(max = 120) String parentesco,
            @Min(1) @Max(9) short ordem,
            boolean recebeEmergencia,
            boolean acompanhaTrajeto
    ) {}

    public record Contato(
            UUID id,
            String nome,
            String telefone,
            String parentesco,
            short ordem,
            boolean recebeEmergencia,
            boolean acompanhaTrajeto
    ) {
        public static Contato de(ContatoConfianca c) {
            return new Contato(c.getId(), c.getNome(), c.getTelefone(), c.getParentesco(),
                    c.getOrdem(), c.isRecebeEmergencia(), c.isAcompanhaTrajeto());
        }
    }

    /**
     * Acionamento da emergência. Sem "contatoId", o primeiro da ordem é
     * escolhido: na emergência o aplicativo não pode exigir uma decisão.
     */
    public record PedidoAcionamento(
            @NotNull TipoAcionamento tipo,
            UUID contatoId,
            @Size(max = 500) String observacao
    ) {}

    public record Acionamento(
            UUID id,
            UUID contatoId,
            String contatoNome,
            String contatoTelefone,
            TipoAcionamento tipo,
            OffsetDateTime acionadoEm,
            String observacao
    ) {
        public static Acionamento de(AcionamentoEmergencia a, ContatoConfianca c) {
            return new Acionamento(a.getId(), a.getContatoId(),
                    c == null ? null : c.getNome(),
                    c == null ? null : c.getTelefone(),
                    a.getTipo(), a.getAcionadoEm(), a.getObservacao());
        }
    }
}
