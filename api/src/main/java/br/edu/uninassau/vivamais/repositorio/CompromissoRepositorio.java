package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.Compromisso;
import br.edu.uninassau.vivamais.dominio.tipo.SituacaoCompromisso;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface CompromissoRepositorio extends JpaRepository<Compromisso, UUID> {

    /**
     * A agenda de uma janela de tempo. O serviço resolve o "dia do usuário"
     * antes de chamar, porque isso depende do fuso e é decisão de aplicação.
     *
     * A situação excluída vem como parâmetro, e não como literal: um literal
     * de enum em JPQL é traduzido para um cast ao nome do tipo Java, que não
     * existe no PostgreSQL.
     */
    @Query("""
           SELECT c FROM Compromisso c
           WHERE c.contaId = :conta
             AND c.inicio >= :de AND c.inicio < :ate
             AND c.situacao <> :excluir
           ORDER BY c.inicio
           """)
    List<Compromisso> daJanela(@Param("conta") UUID conta,
                               @Param("de") OffsetDateTime de,
                               @Param("ate") OffsetDateTime ate,
                               @Param("excluir") SituacaoCompromisso excluir);
}
