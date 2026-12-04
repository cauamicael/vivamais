package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.OcorrenciaLembrete;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OcorrenciaRepositorio extends JpaRepository<OcorrenciaLembrete, UUID> {}
