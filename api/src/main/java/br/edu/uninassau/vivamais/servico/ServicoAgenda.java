package br.edu.uninassau.vivamais.servico;

import br.edu.uninassau.vivamais.dominio.Compromisso;
import br.edu.uninassau.vivamais.dominio.Lembrete;
import br.edu.uninassau.vivamais.dominio.OcorrenciaLembrete;
import br.edu.uninassau.vivamais.dominio.tipo.SituacaoCompromisso;
import br.edu.uninassau.vivamais.erro.RecursoInexistente;
import br.edu.uninassau.vivamais.payload.AgendaPayload.ItemAgenda;
import br.edu.uninassau.vivamais.payload.AgendaPayload.NovoCompromisso;
import br.edu.uninassau.vivamais.repositorio.CompromissoRepositorio;
import br.edu.uninassau.vivamais.repositorio.LembreteRepositorio;
import br.edu.uninassau.vivamais.repositorio.OcorrenciaRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

/**
 * Agenda do titular.
 *
 * Cadastrar um compromisso com aviso cria duas coisas numa transação só: o
 * compromisso e o aviso correspondente. Se o aviso falhar, o compromisso não
 * fica no banco prometendo um lembrete que não existe.
 */
@Service
public class ServicoAgenda {

    private final CompromissoRepositorio compromissos;
    private final LembreteRepositorio lembretes;
    private final OcorrenciaRepositorio ocorrencias;

    public ServicoAgenda(CompromissoRepositorio compromissos, LembreteRepositorio lembretes,
                         OcorrenciaRepositorio ocorrencias) {
        this.compromissos = compromissos;
        this.lembretes = lembretes;
        this.ocorrencias = ocorrencias;
    }

    /** A agenda de um dia. Sem data, o dia de hoje. */
    @Transactional(readOnly = true)
    public List<ItemAgenda> doDia(UUID conta, LocalDate dia) {
        LocalDate alvo = dia != null ? dia : LocalDate.now();
        ZoneId fuso = ZoneId.systemDefault();
        OffsetDateTime de = alvo.atStartOfDay(fuso).toOffsetDateTime();
        OffsetDateTime ate = alvo.plusDays(1).atStartOfDay(fuso).toOffsetDateTime();

        return compromissos.daJanela(conta, de, ate, SituacaoCompromisso.CANCELADO)
                .stream().map(ItemAgenda::de).toList();
    }

    @Transactional
    public ItemAgenda cadastrar(UUID conta, NovoCompromisso pedido) {
        Compromisso c = compromissos.save(new Compromisso(
                conta, pedido.titulo().trim(), pedido.categoria(), pedido.local(),
                pedido.observacao(), pedido.inicio(), pedido.duracaoMinutos()));

        if (pedido.avisarAntesMinutos() != null) {
            Lembrete lembrete = lembretes.save(
                    Lembrete.paraCompromisso(c, pedido.avisarAntesMinutos(), null));
            ocorrencias.save(new OcorrenciaLembrete(
                    lembrete, c.getInicio().minusMinutes(pedido.avisarAntesMinutos())));
        }
        return ItemAgenda.de(c);
    }

    @Transactional
    public ItemAgenda concluir(UUID compromissoId) {
        Compromisso c = buscar(compromissoId);
        c.concluir();
        return ItemAgenda.de(compromissos.saveAndFlush(c));
    }

    /** Desfaz uma conclusão marcada por engano — toque errado é comum. */
    @Transactional
    public ItemAgenda reabrir(UUID compromissoId) {
        Compromisso c = buscar(compromissoId);
        c.reabrir();
        return ItemAgenda.de(compromissos.saveAndFlush(c));
    }

    /** Cancelar não apaga: o compromisso sai da agenda e fica no histórico. */
    @Transactional
    public void cancelar(UUID compromissoId) {
        Compromisso c = buscar(compromissoId);
        c.cancelar();
        compromissos.save(c);
    }

    private Compromisso buscar(UUID id) {
        return compromissos.findById(id)
                .orElseThrow(() -> new RecursoInexistente("Compromisso", id));
    }
}
