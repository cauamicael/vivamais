package br.edu.uninassau.vivamais.payload;

import br.edu.uninassau.vivamais.dominio.Consentimento;
import br.edu.uninassau.vivamais.dominio.Conta;
import br.edu.uninassau.vivamais.dominio.PreferenciaAcessibilidade;
import br.edu.uninassau.vivamais.dominio.tipo.FinalidadeDado;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Meu perfil: titular, acessibilidade e consentimentos. */
public final class PerfilPayload {

    private PerfilPayload() {}

    public record Perfil(
            UUID id,
            String nome,
            String email,
            String telefone,
            Acessibilidade acessibilidade,
            List<ConsentimentoItem> consentimentos
    ) {
        public static Perfil de(Conta c, PreferenciaAcessibilidade p, List<ConsentimentoItem> cs) {
            return new Perfil(c.getId(), c.getNome(), c.getEmail(), c.getTelefone(),
                    Acessibilidade.de(p), cs);
        }
    }

    public record Acessibilidade(
            BigDecimal escalaTexto,
            boolean altoContraste,
            boolean leituraEmVoz,
            boolean avisoSonoro,
            boolean avisoVibracao
    ) {
        public static Acessibilidade de(PreferenciaAcessibilidade p) {
            if (p == null) {
                return null;
            }
            return new Acessibilidade(p.getEscalaTexto(), p.isAltoContraste(), p.isLeituraEmVoz(),
                    p.isAvisoSonoro(), p.isAvisoVibracao());
        }
    }

    /**
     * A escala de texto é validada aqui e no banco. Os valores aceitos são os
     * mesmos em que a interface foi desenhada e testada.
     */
    public record AjusteAcessibilidade(
            @NotNull @DecimalMin("1.0") @DecimalMax("2.0") BigDecimal escalaTexto,
            boolean altoContraste,
            boolean leituraEmVoz,
            boolean avisoSonoro,
            boolean avisoVibracao
    ) {}

    public record PedidoConsentimento(
            @NotNull FinalidadeDado finalidade,
            @NotBlank @Size(max = 120) String versaoTermo
    ) {}

    public record ConsentimentoItem(
            UUID id,
            FinalidadeDado finalidade,
            String versaoTermo,
            OffsetDateTime concedidoEm,
            OffsetDateTime revogadoEm,
            boolean vigente
    ) {
        public static ConsentimentoItem de(Consentimento c) {
            return new ConsentimentoItem(c.getId(), c.getFinalidade(), c.getVersaoTermo(),
                    c.getConcedidoEm(), c.getRevogadoEm(), c.vigente());
        }
    }
}
