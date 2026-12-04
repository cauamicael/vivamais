package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.Consentimento;
import br.edu.uninassau.vivamais.dominio.tipo.FinalidadeDado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ConsentimentoRepositorio extends JpaRepository<Consentimento, UUID> {

    List<Consentimento> findByContaIdOrderByConcedidoEmDesc(UUID contaId);

    /** O consentimento em vigor para a finalidade, se houver. */
    Optional<Consentimento> findByContaIdAndFinalidadeAndRevogadoEmIsNull(UUID contaId,
                                                                          FinalidadeDado finalidade);
}
