package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.PreferenciaAcessibilidade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PreferenciaRepositorio extends JpaRepository<PreferenciaAcessibilidade, UUID> {}
