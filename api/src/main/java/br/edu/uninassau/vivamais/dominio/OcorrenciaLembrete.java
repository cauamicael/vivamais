package br.edu.uninassau.vivamais.dominio;

import br.edu.uninassau.vivamais.dominio.tipo.SituacaoOcorrencia;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Um aviso concreto e o seu desfecho. É daqui que sai a resposta para a
 * pergunta que importa: quantos avisos ficaram sem resposta.
 *
 * Os carimbos de aviso e de resposta são mantidos pelo banco (gatilho
 * ocorrencia_ajusta_resposta); aqui mudamos apenas a situação.
 */
@Entity
@Table(name = "ocorrencia_lembrete")
public class OcorrenciaLembrete {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "uuid")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lembrete_id")
    private Lembrete lembrete;

    private OffsetDateTime momento;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(columnDefinition = "situacao_ocorrencia")
    private SituacaoOcorrencia situacao;

    @Column(name = "avisado_em", insertable = false, updatable = false)
    private OffsetDateTime avisadoEm;

    @Column(name = "respondido_em", insertable = false, updatable = false)
    private OffsetDateTime respondidoEm;

    protected OcorrenciaLembrete() {}

    public OcorrenciaLembrete(Lembrete lembrete, OffsetDateTime momento) {
        this.lembrete = lembrete;
        this.momento = momento;
        this.situacao = SituacaoOcorrencia.AGENDADA;
    }

    /** O titular disse que tomou o remédio ou que cumpriu o compromisso. */
    public void confirmar() { this.situacao = SituacaoOcorrencia.CONFIRMADA; }

    /** O titular descartou o aviso de propósito (não conta como falha). */
    public void dispensar() { this.situacao = SituacaoOcorrencia.DISPENSADA; }

    /** O aparelho exibiu o aviso. */
    public void marcarAvisado() { this.situacao = SituacaoOcorrencia.AVISADA; }

    public boolean respondida() {
        return situacao == SituacaoOcorrencia.CONFIRMADA || situacao == SituacaoOcorrencia.DISPENSADA;
    }

    public UUID getId() { return id; }
    public Lembrete getLembrete() { return lembrete; }
    public OffsetDateTime getMomento() { return momento; }
    public SituacaoOcorrencia getSituacao() { return situacao; }
    public OffsetDateTime getAvisadoEm() { return avisadoEm; }
    public OffsetDateTime getRespondidoEm() { return respondidoEm; }
}
