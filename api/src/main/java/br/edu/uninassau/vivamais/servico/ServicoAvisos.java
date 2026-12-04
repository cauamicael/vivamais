package br.edu.uninassau.vivamais.servico;

import br.edu.uninassau.vivamais.dominio.Medicamento;
import br.edu.uninassau.vivamais.dominio.OcorrenciaLembrete;
import br.edu.uninassau.vivamais.dominio.Posologia;
import br.edu.uninassau.vivamais.erro.RecursoInexistente;
import br.edu.uninassau.vivamais.payload.AvisoPayload;
import br.edu.uninassau.vivamais.repositorio.ConsultaRepositorio;
import br.edu.uninassau.vivamais.repositorio.MedicamentoRepositorio;
import br.edu.uninassau.vivamais.repositorio.OcorrenciaRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Lembretes: o que avisar e o que o titular respondeu.
 *
 * A lista vem da view tela_proximos_avisos, que já junta remédio e
 * compromisso. Confirmar um aviso de remédio também desconta o estoque — é a
 * única forma de o aplicativo saber que a caixa está acabando sem pedir ao
 * usuário que conte comprimidos.
 */
@Service
public class ServicoAvisos {

    private final ConsultaRepositorio consultas;
    private final OcorrenciaRepositorio ocorrencias;
    private final MedicamentoRepositorio medicamentos;

    public ServicoAvisos(ConsultaRepositorio consultas, OcorrenciaRepositorio ocorrencias,
                         MedicamentoRepositorio medicamentos) {
        this.consultas = consultas;
        this.ocorrencias = ocorrencias;
        this.medicamentos = medicamentos;
    }

    /**
     * Próximos avisos. Antes de ler, garante que os avisos de medicamento de
     * hoje e de amanhã já existem: o app pode ter ficado dias fechado.
     */
    @Transactional
    public List<AvisoPayload> proximos(UUID conta) {
        LocalDate hoje = LocalDate.now();
        consultas.gerarAvisosDoDia(conta, hoje);
        consultas.gerarAvisosDoDia(conta, hoje.plusDays(1));

        return consultas.proximosAvisos(conta).stream().map(AvisoPayload::de).toList();
    }

    /** "Já tomei" / "já fiz". */
    @Transactional
    public void confirmar(UUID ocorrenciaId) {
        OcorrenciaLembrete o = buscar(ocorrenciaId);
        o.confirmar();
        ocorrencias.saveAndFlush(o);
        descontarEstoqueSeForRemedio(o);
    }

    /** "Não vou tomar agora" — descartado de propósito, não conta como falha. */
    @Transactional
    public void dispensar(UUID ocorrenciaId) {
        OcorrenciaLembrete o = buscar(ocorrenciaId);
        o.dispensar();
        ocorrencias.save(o);
    }

    /** O aparelho exibiu o aviso ao titular. */
    @Transactional
    public void marcarAvisado(UUID ocorrenciaId) {
        OcorrenciaLembrete o = buscar(ocorrenciaId);
        o.marcarAvisado();
        ocorrencias.save(o);
    }

    private void descontarEstoqueSeForRemedio(OcorrenciaLembrete o) {
        Posologia posologia = o.getLembrete().getPosologia();
        if (posologia == null) {
            return;
        }
        Medicamento m = posologia.getMedicamento();
        m.descontarDose();
        medicamentos.save(m);
    }

    private OcorrenciaLembrete buscar(UUID id) {
        return ocorrencias.findById(id)
                .orElseThrow(() -> new RecursoInexistente("Aviso", id));
    }
}
