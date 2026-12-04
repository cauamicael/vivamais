package br.edu.uninassau.vivamais.payload;

import br.edu.uninassau.vivamais.dominio.Compromisso;
import br.edu.uninassau.vivamais.dominio.tipo.CategoriaCompromisso;
import br.edu.uninassau.vivamais.dominio.tipo.SituacaoCompromisso;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

/** Entrada e saida da agenda. */
public final class AgendaPayload {

    private AgendaPayload() {}

    /**
     * Cadastro de um compromisso. "avisarAntesMinutos" nulo significa que o
     * titular nao quer lembrete para este item.
     */
    public record NovoCompromisso(
            @NotBlank @Size(min = 2, max = 120) String titulo,
            @NotNull CategoriaCompromisso categoria,
            @Size(max = 120) String local,
            @Size(max = 500) String observacao,
            @NotNull @Future OffsetDateTime inicio,
            @Min(1) @Max(1440) Integer duracaoMinutos,
            @Min(0) @Max(1440) Short avisarAntesMinutos
    ) {}

    public record ItemAgenda(
            UUID id,
            String titulo,
            CategoriaCompromisso categoria,
            String local,
            String observacao,
            OffsetDateTime inicio,
            @JsonFormat(pattern = "HH:mm") LocalTime horario,
            Integer duracaoMinutos,
            SituacaoCompromisso situacao
    ) {
        public static ItemAgenda de(Compromisso c) {
            // O banco guarda timestamptz e o driver entrega em UTC. O cartão da
            // agenda mostra a hora do relógio do titular, então a conversão para
            // o fuso local acontece aqui — sem ela, "07:30" vira "10:30".
            OffsetDateTime inicio = c.getInicio()
                    .atZoneSameInstant(ZoneId.systemDefault())
                    .toOffsetDateTime();

            return new ItemAgenda(c.getId(), c.getTitulo(), c.getCategoria(), c.getLocal(),
                    c.getObservacao(), inicio, inicio.toLocalTime(),
                    c.getDuracaoMinutos(), c.getSituacao());
        }
    }
}
