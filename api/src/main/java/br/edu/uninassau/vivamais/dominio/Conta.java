package br.edu.uninassau.vivamais.dominio;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Titular do VIVA+. O produto é de uso individual: quem abre o aplicativo é a
 * própria pessoa 60+, e não um cuidador operando em nome dela.
 */
@Entity
@Table(name = "conta")
public class Conta {

    @Id
    @Column(columnDefinition = "uuid")
    private UUID id;

    private String nome;
    private String email;
    private String telefone;
    private LocalDate nascimento;
    private boolean ativa;

    @Column(name = "registrado_em", insertable = false, updatable = false)
    private OffsetDateTime registradoEm;

    protected Conta() {}

    public UUID getId() { return id; }
    public String getNome() { return nome; }
    public String getEmail() { return email; }
    public String getTelefone() { return telefone; }
    public LocalDate getNascimento() { return nascimento; }
    public boolean isAtiva() { return ativa; }
    public OffsetDateTime getRegistradoEm() { return registradoEm; }
}
