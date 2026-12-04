package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.PontoTrajeto;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PontoRepositorio extends JpaRepository<PontoTrajeto, Long> {}
