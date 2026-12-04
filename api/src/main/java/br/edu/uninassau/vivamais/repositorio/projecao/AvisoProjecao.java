package br.edu.uninassau.vivamais.repositorio.projecao;

import java.time.Instant;
import java.util.UUID;

/** Linha da view tela_proximos_avisos. */
public interface AvisoProjecao {
    UUID getOcorrenciaId();
    String getOrigem();
    Instant getMomento();
    String getSituacao();
    String getTitulo();
    String getComplemento();
    String getCategoria();
}
