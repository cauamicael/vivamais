package br.edu.uninassau.vivamais.dominio;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Como o titular quer ver e ouvir o aplicativo. É o primeiro registro lido a
 * cada abertura: a tela precisa nascer já no tamanho certo, sem "pular".
 */
@Entity
@Table(name = "preferencia_acessibilidade")
public class PreferenciaAcessibilidade {

    @Id
    @Column(name = "conta_id", columnDefinition = "uuid")
    private UUID contaId;

    @Column(name = "escala_texto")
    private BigDecimal escalaTexto;

    @Column(name = "alto_contraste")
    private boolean altoContraste;

    @Column(name = "leitura_em_voz")
    private boolean leituraEmVoz;

    @Column(name = "aviso_sonoro")
    private boolean avisoSonoro;

    @Column(name = "aviso_vibracao")
    private boolean avisoVibracao;

    protected PreferenciaAcessibilidade() {}

    public PreferenciaAcessibilidade(UUID contaId) {
        this.contaId = contaId;
        this.escalaTexto = BigDecimal.valueOf(1.0);
        this.avisoSonoro = true;
        this.avisoVibracao = true;
    }

    /** Aplica as preferências escolhidas na tela de acessibilidade. */
    public void ajustar(BigDecimal escalaTexto, boolean altoContraste, boolean leituraEmVoz,
                        boolean avisoSonoro, boolean avisoVibracao) {
        this.escalaTexto = escalaTexto;
        this.altoContraste = altoContraste;
        this.leituraEmVoz = leituraEmVoz;
        this.avisoSonoro = avisoSonoro;
        this.avisoVibracao = avisoVibracao;
    }

    public UUID getContaId() { return contaId; }
    public BigDecimal getEscalaTexto() { return escalaTexto; }
    public boolean isAltoContraste() { return altoContraste; }
    public boolean isLeituraEmVoz() { return leituraEmVoz; }
    public boolean isAvisoSonoro() { return avisoSonoro; }
    public boolean isAvisoVibracao() { return avisoVibracao; }
}
