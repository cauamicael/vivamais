package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.Medicamento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MedicamentoRepositorio extends JpaRepository<Medicamento, UUID> {

    List<Medicamento> findByContaIdAndAtivoTrueOrderByNome(UUID contaId);
}
