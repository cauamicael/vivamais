package br.edu.uninassau.vivamais.dominio;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Como o remédio é tomado: de quantas em quantas horas, a partir de que
 * horário. É a forma como a receita é escrita e como o usuário fala.
 */
@Entity
@Table(name = "posologia")
public class Posologia {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(columnDefinition = "uuid")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicamento_id")
    private Medicamento medicamento;

    @Column(name = "intervalo_horas")
    private short intervaloHoras;

    @Column(name = "primeira_dose")
    private LocalTime primeiraDose;

    private LocalDate inicio;
    private LocalDate fim;
    private boolean ativa;

    protected Posologia() {}

    public Posologia(Medicamento medicamento, short intervaloHoras, LocalTime primeiraDose,
                     LocalDate inicio, LocalDate fim) {
        this.medicamento = medicamento;
        this.intervaloHoras = intervaloHoras;
        this.primeiraDose = primeiraDose;
        this.inicio = inicio != null ? inicio : LocalDate.now();
        this.fim = fim;
        this.ativa = true;
    }

    public int dosesPorDia() { return 24 / intervaloHoras; }

    public void encerrar() { this.ativa = false; }

    public UUID getId() { return id; }
    public Medicamento getMedicamento() { return medicamento; }
    public short getIntervaloHoras() { return intervaloHoras; }
    public LocalTime getPrimeiraDose() { return primeiraDose; }
    public LocalDate getInicio() { return inicio; }
    public LocalDate getFim() { return fim; }
    public boolean isAtiva() { return ativa; }
}
