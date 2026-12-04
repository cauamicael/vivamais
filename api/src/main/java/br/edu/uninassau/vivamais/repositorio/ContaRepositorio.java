package br.edu.uninassau.vivamais.repositorio;

import br.edu.uninassau.vivamais.dominio.Conta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ContaRepositorio extends JpaRepository<Conta, UUID> {}
