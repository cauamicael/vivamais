package br.edu.uninassau.vivamais.dominio;

import br.edu.uninassau.vivamais.dominio.tipo.CategoriaCompromisso;
import br.edu.uninassau.vivamais.dominio.tipo.SituacaoCompromisso;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Item da agenda. Acontece uma vez, numa data e hora — diferente do remédio,
 * cuja repetição é a regra e mora em {@link Posologia}.
 *
 * O carimbo de conclusão não é escrito aqui: o banco o mantém coerente com a
 * situação (gatilho compromisso_ajusta_conclusao), e esta classe apenas o lê.
 */
@Entity
@Table(name = "compromisso")
public class Compromisso {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Column(name = "conta_id", columnDefinition = "uuid")
    private UUID contaId;

    private String titulo;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(columnDefinition = "categoria_compromisso")
    private CategoriaCompromisso categoria;

    @Column(name = "local")
    private String local;

    private String observacao;

    private OffsetDateTime inicio;

    @Column(name = "duracao_minutos")
    private Integer duracaoMinutos;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(columnDefinition = "situacao_compromisso")
    private SituacaoCompromisso situacao;

    @Column(name = "concluido_em", insertable = false, updatable = false)
    private OffsetDateTime concluidoEm;

    protected Compromisso() {}

    public Compromisso(UUID contaId, String titulo, CategoriaCompromisso categoria, String local,
                       String observacao, OffsetDateTime inicio, Integer duracaoMinutos) {
        this.contaId = contaId;
        this.titulo = titulo;
        this.categoria = categoria;
        this.local = local;
        this.observacao = observacao;
        this.inicio = inicio;
        this.duracaoMinutos = duracaoMinutos;
        this.situacao = SituacaoCompromisso.AGENDADO;
    }

    public void concluir()   { this.situacao = SituacaoCompromisso.CONCLUIDO; }
    public void reabrir()    { this.situacao = SituacaoCompromisso.AGENDADO; }
    public void cancelar()   { this.situacao = SituacaoCompromisso.CANCELADO; }

    public UUID getId() { return id; }
    public UUID getContaId() { return contaId; }
    public String getTitulo() { return titulo; }
    public CategoriaCompromisso getCategoria() { return categoria; }
    public String getLocal() { return local; }
    public String getObservacao() { return observacao; }
    public OffsetDateTime getInicio() { return inicio; }
    public Integer getDuracaoMinutos() { return duracaoMinutos; }
    public SituacaoCompromisso getSituacao() { return situacao; }
    public OffsetDateTime getConcluidoEm() { return concluidoEm; }
}
