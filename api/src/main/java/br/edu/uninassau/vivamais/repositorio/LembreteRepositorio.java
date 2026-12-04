package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.Lembrete;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface LembreteRepositorio extends JpaRepository<Lembrete, UUID> {}
