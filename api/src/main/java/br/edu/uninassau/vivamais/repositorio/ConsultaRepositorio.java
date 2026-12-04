package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.Conta;
import br.edu.uninassau.vivamais.repositorio.projecao.AvisoProjecao;
import br.edu.uninassau.vivamais.repositorio.projecao.CompanhiaProjecao;
import br.edu.uninassau.vivamais.repositorio.projecao.ResumoProjecao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Leituras que vêm das views do banco. Elas são o contrato da camada de
 * dados: a aplicação consome a tela já montada, em vez de remontar as mesmas
 * junções em cada serviço.
 *
 * Os apelidos entre aspas preservam o camelCase esperado pelas projeções.
 */
public interface ConsultaRepositorio extends JpaRepository<Conta, UUID> {

    @Query(value = """
        SELECT ocorrencia_id AS "ocorrenciaId",
               origem        AS "origem",
               momento       AS "momento",
               situacao      AS "situacao",
               titulo        AS "titulo",
               complemento   AS "complemento",
               categoria     AS "categoria"
        FROM vivamais.tela_proximos_avisos
        WHERE conta_id = :conta
        """, nativeQuery = true)
    List<AvisoProjecao> proximosAvisos(@Param("conta") UUID conta);

    @Query(value = """
        SELECT trajeto_id         AS "trajetoId",
               destino            AS "destino",
               iniciado_em        AS "iniciadoEm",
               previsao_minutos   AS "previsaoMinutos",
               contato_nome       AS "contatoNome",
               contato_telefone   AS "contatoTelefone",
               latitude           AS "latitude",
               longitude          AS "longitude",
               posicao_em         AS "posicaoEm",
               minutos_em_curso   AS "minutosEmCurso",
               passou_do_previsto AS "passouDoPrevisto"
        FROM vivamais.tela_companhia_ativa
        WHERE conta_id = :conta
        """, nativeQuery = true)
    Optional<CompanhiaProjecao> companhiaAtiva(@Param("conta") UUID conta);

    @Query(value = """
        SELECT titular                AS "titular",
               avisos_dados           AS "avisosDados",
               avisos_confirmados     AS "avisosConfirmados",
               avisos_sem_resposta    AS "avisosSemResposta",
               percentual_confirmado  AS "percentualConfirmado",
               compromissos           AS "compromissos",
               compromissos_cumpridos AS "compromissosCumpridos",
               trajetos               AS "trajetos"
        FROM vivamais.relatorio_semana
        WHERE conta_id = :conta
        """, nativeQuery = true)
    Optional<ResumoProjecao> resumoDaSemana(@Param("conta") UUID conta);

    /** Gera os avisos de medicamento do dia. Pode ser chamada mais de uma vez. */
    @Query(value = "SELECT vivamais.gerar_ocorrencias_do_dia(:conta, :dia)", nativeQuery = true)
    int gerarAvisosDoDia(@Param("conta") UUID conta, @Param("dia") java.time.LocalDate dia);
}
