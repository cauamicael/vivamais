package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.AcionamentoEmergencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AcionamentoRepositorio extends JpaRepository<AcionamentoEmergencia, UUID> {

    List<AcionamentoEmergencia> findTop20ByContaIdOrderByAcionadoEmDesc(UUID contaId);
}
