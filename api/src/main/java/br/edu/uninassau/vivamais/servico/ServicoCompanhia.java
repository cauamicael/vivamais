package br.edu.uninassau.vivamais.servico;

import br.edu.uninassau.vivamais.dominio.PontoTrajeto;
import br.edu.uninassau.vivamais.dominio.Trajeto;
import br.edu.uninassau.vivamais.dominio.tipo.SituacaoTrajeto;
import br.edu.uninassau.vivamais.erro.RecursoInexistente;
import br.edu.uninassau.vivamais.payload.CompanhiaPayload.Acompanhamento;
import br.edu.uninassau.vivamais.payload.CompanhiaPayload.IniciarTrajeto;
import br.edu.uninassau.vivamais.payload.CompanhiaPayload.NovaPosicao;
import br.edu.uninassau.vivamais.payload.CompanhiaPayload.TrajetoResumo;
import br.edu.uninassau.vivamais.repositorio.ConsultaRepositorio;
import br.edu.uninassau.vivamais.repositorio.PontoRepositorio;
import br.edu.uninassau.vivamais.repositorio.TrajetoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Modo Companhia.
 *
 * Duas regras não aparecem neste código de propósito: "só com consentimento
 * de localização" e "só um trajeto em andamento". Ambas são garantidas pelo
 * banco. Repeti-las aqui criaria duas verdades sobre a mesma coisa — e a que
 * vale é a do banco, porque nenhuma rota consegue contorná-la.
 *
 * Quando o banco recusa, o TratadorDeErros traduz a violação em uma mensagem
 * que o aplicativo mostra ao titular.
 */
@Service
public class ServicoCompanhia {

    private final TrajetoRepositorio trajetos;
    private final PontoRepositorio pontos;
    private final ConsultaRepositorio consultas;

    public ServicoCompanhia(TrajetoRepositorio trajetos, PontoRepositorio pontos,
                            ConsultaRepositorio consultas) {
        this.trajetos = trajetos;
        this.pontos = pontos;
        this.consultas = consultas;
    }

    @Transactional
    public TrajetoResumo iniciar(UUID conta, IniciarTrajeto pedido) {
        Trajeto t = new Trajeto(conta, pedido.contatoId(), pedido.destino().trim(),
                pedido.previsaoMinutos());
        return TrajetoResumo.de(trajetos.saveAndFlush(t));
    }

    /** Uma posição enviada pelo aparelho durante a saída. */
    @Transactional
    public void registrarPosicao(UUID trajetoId, NovaPosicao posicao) {
        Trajeto t = buscar(trajetoId);
        pontos.saveAndFlush(new PontoTrajeto(t, posicao.latitude(), posicao.longitude(),
                posicao.precisaoMetros()));
    }

    /** Chegou ao destino. */
    @Transactional
    public TrajetoResumo encerrar(UUID trajetoId) {
        Trajeto t = buscar(trajetoId);
        t.concluir();
        return TrajetoResumo.de(trajetos.save(t));
    }

    /** Encerrado sem chegada confirmada (desistência, bateria, app fechado). */
    @Transactional
    public TrajetoResumo interromper(UUID trajetoId) {
        Trajeto t = buscar(trajetoId);
        t.interromper();
        return TrajetoResumo.de(trajetos.save(t));
    }

    /** O acompanhamento em curso, com a última posição conhecida. */
    @Transactional(readOnly = true)
    public Optional<Acompanhamento> emCurso(UUID conta) {
        return consultas.companhiaAtiva(conta).map(Acompanhamento::de);
    }

    @Transactional(readOnly = true)
    public List<TrajetoResumo> historico(UUID conta) {
        return trajetos.findTop10ByContaIdOrderByIniciadoEmDesc(conta).stream()
                .map(TrajetoResumo::de).toList();
    }

    @Transactional(readOnly = true)
    public Optional<TrajetoResumo> ativo(UUID conta) {
        return trajetos.findByContaIdAndSituacao(conta, SituacaoTrajeto.EM_ANDAMENTO)
                .map(TrajetoResumo::de);
    }

    private Trajeto buscar(UUID id) {
        return trajetos.findById(id)
                .orElseThrow(() -> new RecursoInexistente("Trajeto", id));
    }
}
