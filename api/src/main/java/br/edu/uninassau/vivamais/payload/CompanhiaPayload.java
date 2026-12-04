package br.edu.uninassau.vivamais.payload;

import br.edu.uninassau.vivamais.dominio.Trajeto;
import br.edu.uninassau.vivamais.dominio.tipo.SituacaoTrajeto;
import br.edu.uninassau.vivamais.repositorio.projecao.CompanhiaProjecao;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

/** Modo Companhia. */
public final class CompanhiaPayload {

    private CompanhiaPayload() {}

    public record IniciarTrajeto(
            @NotBlank @Size(min = 2, max = 120) String destino,
            UUID contatoId,
            @Min(1) @Max(480) Short previsaoMinutos
    ) {}

    public record NovaPosicao(
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude,
            @DecimalMin("0.0") BigDecimal precisaoMetros
    ) {}

    public record TrajetoResumo(
            UUID id,
            String destino,
            UUID contatoId,
            Short previsaoMinutos,
            OffsetDateTime iniciadoEm,
            OffsetDateTime encerradoEm,
            SituacaoTrajeto situacao
    ) {
        public static TrajetoResumo de(Trajeto t) {
            return new TrajetoResumo(t.getId(), t.getDestino(), t.getContatoId(),
                    t.getPrevisaoMinutos(), t.getIniciadoEm(), t.getEncerradoEm(), t.getSituacao());
        }
    }

    /** O que se acompanha enquanto a saída está em curso. */
    public record Acompanhamento(
            UUID trajetoId,
            String destino,
            OffsetDateTime iniciadoEm,
            Short previsaoMinutos,
            Integer minutosEmCurso,
            boolean passouDoPrevisto,
            String contatoNome,
            String contatoTelefone,
            BigDecimal latitude,
            BigDecimal longitude,
            OffsetDateTime posicaoEm
    ) {
        public static Acompanhamento de(CompanhiaProjecao v) {
            return new Acompanhamento(v.getTrajetoId(), v.getDestino(), local(v.getIniciadoEm()),
                    v.getPrevisaoMinutos(), v.getMinutosEmCurso(),
                    Boolean.TRUE.equals(v.getPassouDoPrevisto()),
                    v.getContatoNome(), v.getContatoTelefone(),
                    v.getLatitude(), v.getLongitude(), local(v.getPosicaoEm()));
        }

        private static OffsetDateTime local(Instant i) {
            return i == null ? null : i.atZone(ZoneId.systemDefault()).toOffsetDateTime();
        }
    }
}
