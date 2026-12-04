package br.edu.uninassau.vivamais.dominio;

import jakarta.persistence.*;

import java.util.UUID;

/** Remédio de uso do titular, com o controle de estoque que evita acabar sem avisar. */
@Entity
@Table(name = "medicamento")
public class Medicamento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Column(name = "conta_id", columnDefinition = "uuid")
    private UUID contaId;

    private String nome;
    private String dose;
    private String instrucao;

    @Column(name = "estoque_atual")
    private Integer estoqueAtual;

    @Column(name = "estoque_alerta")
    private Integer estoqueAlerta;

    private boolean ativo;

    protected Medicamento() {}

    public Medicamento(UUID contaId, String nome, String dose, String instrucao,
                       Integer estoqueAtual, Integer estoqueAlerta) {
        this.contaId = contaId;
        this.nome = nome;
        this.dose = dose;
        this.instrucao = instrucao;
        this.estoqueAtual = estoqueAtual;
        this.estoqueAlerta = estoqueAlerta;
        this.ativo = true;
    }

    /** Desconta uma dose do estoque, quando o titular confirma que tomou. */
    public void descontarDose() {
        if (estoqueAtual != null && estoqueAtual > 0) {
            estoqueAtual = estoqueAtual - 1;
        }
    }

    /** Verdadeiro quando é hora de avisar que o remédio está acabando. */
    public boolean estoqueBaixo() {
        return estoqueAtual != null && estoqueAlerta != null && estoqueAtual <= estoqueAlerta;
    }

    public void desativar() { this.ativo = false; }

    public UUID getId() { return id; }
    public UUID getContaId() { return contaId; }
    public String getNome() { return nome; }
    public String getDose() { return dose; }
    public String getInstrucao() { return instrucao; }
    public Integer getEstoqueAtual() { return estoqueAtual; }
    public Integer getEstoqueAlerta() { return estoqueAlerta; }
    public boolean isAtivo() { return ativo; }
}
