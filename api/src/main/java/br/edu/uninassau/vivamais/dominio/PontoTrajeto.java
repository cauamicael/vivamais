package br.edu.uninassau.vivamais.dominio;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Uma posição coletada durante o trajeto. Dado sujeito a descarte por
 * retenção: o rastro não fica guardado para sempre (ver
 * descartar_pontos_antigos no banco).
 */
@Entity
@Table(name = "ponto_trajeto")
public class PontoTrajeto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "trajeto_id")
    private Trajeto trajeto;

    private BigDecimal latitude;
    private BigDecimal longitude;

    @Column(name = "precisao_metros")
    private BigDecimal precisaoMetros;

    @Column(name = "registrado_em", insertable = false, updatable = false)
    private OffsetDateTime registradoEm;

    protected PontoTrajeto() {}

    public PontoTrajeto(Trajeto trajeto, BigDecimal latitude, BigDecimal longitude,
                        BigDecimal precisaoMetros) {
        this.trajeto = trajeto;
        this.latitude = latitude;
        this.longitude = longitude;
        this.precisaoMetros = precisaoMetros;
    }

    public Long getId() { return id; }
    public Trajeto getTrajeto() { return trajeto; }
    public BigDecimal getLatitude() { return latitude; }
    public BigDecimal getLongitude() { return longitude; }
    public BigDecimal getPrecisaoMetros() { return precisaoMetros; }
    public OffsetDateTime getRegistradoEm() { return registradoEm; }
}
