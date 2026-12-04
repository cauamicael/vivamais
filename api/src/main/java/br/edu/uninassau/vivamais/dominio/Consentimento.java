package br.edu.uninassau.vivamais.dominio;

import br.edu.uninassau.vivamais.dominio.tipo.FinalidadeDado;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Autorização do titular para uma finalidade específica. Revogar não apaga:
 * encerra o registro e mantém o histórico de quando valeu.
 */
@Entity
@Table(name = "consentimento")
public class Consentimento {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "uuid")
    private UUID id;

    @Column(name = "conta_id", columnDefinition = "uuid")
    private UUID contaId;

    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(columnDefinition = "finalidade_dado")
    private FinalidadeDado finalidade;

    @Column(name = "versao_termo")
    private String versaoTermo;

    @Column(name = "concedido_em", insertable = false, updatable = false)
    private OffsetDateTime concedidoEm;

    @Column(name = "revogado_em")
    private OffsetDateTime revogadoEm;

    protected Consentimento() {}

    public Consentimento(UUID contaId, FinalidadeDado finalidade, String versaoTermo) {
        this.contaId = contaId;
        this.finalidade = finalidade;
        this.versaoTermo = versaoTermo;
    }

    public void revogar() {
        if (revogadoEm == null) {
            this.revogadoEm = OffsetDateTime.now();
        }
    }

    public boolean vigente() { return revogadoEm == null; }

    public UUID getId() { return id; }
    public UUID getContaId() { return contaId; }
    public FinalidadeDado getFinalidade() { return finalidade; }
    public String getVersaoTermo() { return versaoTermo; }
    public OffsetDateTime getConcedidoEm() { return concedidoEm; }
    public OffsetDateTime getRevogadoEm() { return revogadoEm; }
}
