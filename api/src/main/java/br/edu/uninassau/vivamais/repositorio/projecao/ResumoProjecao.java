package br.edu.uninassau.vivamais.repositorio.projecao;

/** Linha da view relatorio_semana. */
public interface ResumoProjecao {
    String getTitular();
    Long getAvisosDados();
    Long getAvisosConfirmados();
    Long getAvisosSemResposta();
    Double getPercentualConfirmado();
    Long getCompromissos();
    Long getCompromissosCumpridos();
    Long getTrajetos();
}
