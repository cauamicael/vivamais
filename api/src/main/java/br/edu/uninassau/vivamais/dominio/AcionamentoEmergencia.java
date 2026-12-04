package br.edu.uninassau.vivamais.dominio;

import br.edu.uninassau.vivamais.dominio.tipo.TipoAcionamento;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Registro de um uso do botão de emergência. Guardado mesmo que o contato
 * seja removido depois: o episódio aconteceu e faz parte do histórico.
 */
@Entity
@Table(name = "acionamento_emergencia")
public class AcionamentoEmergencia {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Column(name = "conta_id", columnDefinition = "uuid")
    private UUID contaId;

    @Column(name = "contato_id", columnDefinition = "uuid")
    private UUID contatoId;

    @Column(name = "trajeto_id", columnDefinition = "uuid")
    private UUID trajetoId;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(columnDefinition = "tipo_acionamento")
    private TipoAcionamento tipo;

    @Column(name = "acionado_em", insertable = false, updatable = false)
    private OffsetDateTime acionadoEm;

    private String observacao;

    protected AcionamentoEmergencia() {}

    public AcionamentoEmergencia(UUID contaId, UUID contatoId, UUID trajetoId,
                                 TipoAcionamento tipo, String observacao) {
        this.contaId = contaId;
        this.contatoId = contatoId;
        this.trajetoId = trajetoId;
        this.tipo = tipo;
        this.observacao = observacao;
    }

    public UUID getId() { return id; }
    public UUID getContaId() { return contaId; }
    public UUID getContatoId() { return contatoId; }
    public UUID getTrajetoId() { return trajetoId; }
    public TipoAcionamento getTipo() { return tipo; }
    public OffsetDateTime getAcionadoEm() { return acionadoEm; }
    public String getObservacao() { return observacao; }
}
