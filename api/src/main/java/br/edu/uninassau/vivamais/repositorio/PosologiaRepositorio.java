package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.Posologia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PosologiaRepositorio extends JpaRepository<Posologia, UUID> {}
