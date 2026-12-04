package br.edu.uninassau.vivamais.payload;

import br.edu.uninassau.vivamais.repositorio.projecao.AvisoProjecao;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.Instant;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

/**
 * O aviso como a tela inicial o mostra: horário em destaque, título e
 * complemento. Remédio e compromisso chegam no mesmo formato — na cabeça do
 * usuário não existe "aba de remédio".
 */
public record AvisoPayload(
        UUID ocorrenciaId,
        String origem,
        OffsetDateTime momento,
        @JsonFormat(pattern = "HH:mm") LocalTime horario,
        String situacao,
        String titulo,
        String complemento,
        String categoria
) {
    public static AvisoPayload de(AvisoProjecao v) {
        OffsetDateTime momento = local(v.getMomento());
        return new AvisoPayload(v.getOcorrenciaId(), v.getOrigem(), momento,
                momento == null ? null : momento.toLocalTime(), v.getSituacao(),
                v.getTitulo(), v.getComplemento(), v.getCategoria());
    }

    /** Consulta nativa entrega timestamptz como Instant; a tela quer o fuso local. */
    private static OffsetDateTime local(Instant i) {
        return i == null ? null : i.atZone(ZoneId.systemDefault()).toOffsetDateTime();
    }
}
