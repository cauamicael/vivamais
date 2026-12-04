package br.edu.uninassau.vivamais.dominio;

import jakarta.persistence.*;

import java.util.UUID;

/** Alguém da rede de apoio do titular: quem é chamado e quem pode acompanhar. */
@Entity
@Table(name = "contato_confianca")
public class ContatoConfianca {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Column(name = "conta_id", columnDefinition = "uuid")
    private UUID contaId;

    private String nome;
    private String telefone;
    private String parentesco;

    /** 1 é o primeiro a ser chamado na emergência. Único por conta. */
    private short ordem;

    @Column(name = "recebe_emergencia")
    private boolean recebeEmergencia;

    @Column(name = "acompanha_trajeto")
    private boolean acompanhaTrajeto;

    protected ContatoConfianca() {}

    public ContatoConfianca(UUID contaId, String nome, String telefone, String parentesco,
                            short ordem, boolean recebeEmergencia, boolean acompanhaTrajeto) {
        this.contaId = contaId;
        this.nome = nome;
        this.telefone = telefone;
        this.parentesco = parentesco;
        this.ordem = ordem;
        this.recebeEmergencia = recebeEmergencia;
        this.acompanhaTrajeto = acompanhaTrajeto;
    }

    public UUID getId() { return id; }
    public UUID getContaId() { return contaId; }
    public String getNome() { return nome; }
    public String getTelefone() { return telefone; }
    public String getParentesco() { return parentesco; }
    public short getOrdem() { return ordem; }
    public boolean isRecebeEmergencia() { return recebeEmergencia; }
    public boolean isAcompanhaTrajeto() { return acompanhaTrajeto; }
}
