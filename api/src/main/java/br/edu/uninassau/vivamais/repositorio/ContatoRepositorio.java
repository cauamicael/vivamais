package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.ContatoConfianca;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ContatoRepositorio extends JpaRepository<ContatoConfianca, UUID> {

    List<ContatoConfianca> findByContaIdOrderByOrdem(UUID contaId);

    /** Quem é chamado na emergência, já na ordem de acionamento. */
    List<ContatoConfianca> findByContaIdAndRecebeEmergenciaTrueOrderByOrdem(UUID contaId);
}
