package br.edu.uninassau.vivamais.dominio;

import br.edu.uninassau.vivamais.dominio.tipo.OrigemLembrete;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * A regra do aviso: "me avise uma hora antes da consulta", "me avise a cada
 * dose". Aponta para um compromisso OU para uma posologia — nunca os dois.
 */
@Entity
@Table(name = "lembrete")
public class Lembrete {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Column(name = "conta_id", columnDefinition = "uuid")
    private UUID contaId;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(columnDefinition = "origem_lembrete")
    private OrigemLembrete origem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "compromisso_id")
    private Compromisso compromisso;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "posologia_id")
    private Posologia posologia;

    @Column(name = "antecedencia_minutos")
    private short antecedenciaMinutos;

    @Column(name = "repetir_apos_minutos")
    private Short repetirAposMinutos;

    private boolean ativo;

    protected Lembrete() {}

    /** Lembrete de um compromisso da agenda. */
    public static Lembrete paraCompromisso(Compromisso compromisso, short antecedenciaMinutos,
                                           Short repetirAposMinutos) {
        Lembrete l = new Lembrete();
        l.contaId = compromisso.getContaId();
        l.origem = OrigemLembrete.COMPROMISSO;
        l.compromisso = compromisso;
        l.antecedenciaMinutos = antecedenciaMinutos;
        l.repetirAposMinutos = repetirAposMinutos;
        l.ativo = true;
        return l;
    }

    /** Lembrete de um horário de remédio. */
    public static Lembrete paraPosologia(UUID contaId, Posologia posologia, Short repetirAposMinutos) {
        Lembrete l = new Lembrete();
        l.contaId = contaId;
        l.origem = OrigemLembrete.MEDICAMENTO;
        l.posologia = posologia;
        l.antecedenciaMinutos = 0;
        l.repetirAposMinutos = repetirAposMinutos;
        l.ativo = true;
        return l;
    }

    public void desativar() { this.ativo = false; }

    public UUID getId() { return id; }
    public UUID getContaId() { return contaId; }
    public OrigemLembrete getOrigem() { return origem; }
    public Compromisso getCompromisso() { return compromisso; }
    public Posologia getPosologia() { return posologia; }
    public short getAntecedenciaMinutos() { return antecedenciaMinutos; }
    public Short getRepetirAposMinutos() { return repetirAposMinutos; }
    public boolean isAtivo() { return ativo; }
}
