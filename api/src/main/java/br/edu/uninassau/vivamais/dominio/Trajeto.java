package br.edu.uninassau.vivamais.dominio;

import br.edu.uninassau.vivamais.dominio.tipo.SituacaoTrajeto;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Uma saída acompanhada pelo Modo Companhia.
 *
 * O banco só aceita a criação se houver consentimento de LOCALIZAÇÃO em vigor,
 * e só permite um trajeto em andamento por titular. Esta classe não repete
 * essas regras: elas são do banco, e tentar duplicá-las em código criaria duas
 * verdades sobre a mesma coisa.
 */
@Entity
@Table(name = "trajeto")
public class Trajeto {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Column(name = "conta_id", columnDefinition = "uuid")
    private UUID contaId;

    @Column(name = "contato_id", columnDefinition = "uuid")
    private UUID contatoId;

    private String destino;

    @Column(name = "previsao_minutos")
    private Short previsaoMinutos;

    @Column(name = "iniciado_em", insertable = false, updatable = false)
    private OffsetDateTime iniciadoEm;

    @Column(name = "encerrado_em")
    private OffsetDateTime encerradoEm;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(columnDefinition = "situacao_trajeto")
    private SituacaoTrajeto situacao;

    protected Trajeto() {}

    public Trajeto(UUID contaId, UUID contatoId, String destino, Short previsaoMinutos) {
        this.contaId = contaId;
        this.contatoId = contatoId;
        this.destino = destino;
        this.previsaoMinutos = previsaoMinutos;
        this.situacao = SituacaoTrajeto.EM_ANDAMENTO;
    }

    /** O titular chegou e encerrou o acompanhamento. */
    public void concluir() {
        this.situacao = SituacaoTrajeto.CONCLUIDO;
        this.encerradoEm = OffsetDateTime.now();
    }

    /** Encerrado sem chegada confirmada (app fechado, bateria, desistência). */
    public void interromper() {
        this.situacao = SituacaoTrajeto.INTERROMPIDO;
        this.encerradoEm = OffsetDateTime.now();
    }

    public boolean emAndamento() { return situacao == SituacaoTrajeto.EM_ANDAMENTO; }

    public UUID getId() { return id; }
    public UUID getContaId() { return contaId; }
    public UUID getContatoId() { return contatoId; }
    public String getDestino() { return destino; }
    public Short getPrevisaoMinutos() { return previsaoMinutos; }
    public OffsetDateTime getIniciadoEm() { return iniciadoEm; }
    public OffsetDateTime getEncerradoEm() { return encerradoEm; }
    public SituacaoTrajeto getSituacao() { return situacao; }
}
