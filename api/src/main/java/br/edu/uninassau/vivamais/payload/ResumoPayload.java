package br.edu.uninassau.vivamais.payload;

import br.edu.uninassau.vivamais.repositorio.projecao.ResumoProjecao;

/** Resumo dos últimos 7 dias, vindo da view relatorio_semana. */
public record ResumoPayload(
        String titular,
        long avisosDados,
        long avisosConfirmados,
        long avisosSemResposta,
        Double percentualConfirmado,
        long compromissos,
        long compromissosCumpridos,
        long trajetos
) {
    public static ResumoPayload de(ResumoProjecao v) {
        return new ResumoPayload(v.getTitular(), zero(v.getAvisosDados()),
                zero(v.getAvisosConfirmados()), zero(v.getAvisosSemResposta()),
                v.getPercentualConfirmado(), zero(v.getCompromissos()),
                zero(v.getCompromissosCumpridos()), zero(v.getTrajetos()));
    }

    private static long zero(Long valor) {
        return valor == null ? 0L : valor;
    }
}
