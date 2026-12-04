package br.edu.uninassau.vivamais.repositorio.projecao;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Linha da view tela_companhia_ativa. */
public interface CompanhiaProjecao {
    UUID getTrajetoId();
    String getDestino();
    Instant getIniciadoEm();
    Short getPrevisaoMinutos();
    String getContatoNome();
    String getContatoTelefone();
    BigDecimal getLatitude();
    BigDecimal getLongitude();
    Instant getPosicaoEm();
    Integer getMinutosEmCurso();
    Boolean getPassouDoPrevisto();
}
