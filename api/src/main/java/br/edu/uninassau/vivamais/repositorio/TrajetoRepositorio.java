package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.Trajeto;
import br.edu.uninassau.vivamais.dominio.tipo.SituacaoTrajeto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TrajetoRepositorio extends JpaRepository<Trajeto, UUID> {

    Optional<Trajeto> findByContaIdAndSituacao(UUID contaId, SituacaoTrajeto situacao);

    List<Trajeto> findTop10ByContaIdOrderByIniciadoEmDesc(UUID contaId);
}
