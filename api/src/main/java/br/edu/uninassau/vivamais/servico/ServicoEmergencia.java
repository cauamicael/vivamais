package br.edu.uninassau.vivamais.servico;

import br.edu.uninassau.vivamais.dominio.AcionamentoEmergencia;
import br.edu.uninassau.vivamais.dominio.ContatoConfianca;
import br.edu.uninassau.vivamais.dominio.Trajeto;
import br.edu.uninassau.vivamais.dominio.tipo.SituacaoTrajeto;
import br.edu.uninassau.vivamais.erro.RecursoInexistente;
import br.edu.uninassau.vivamais.erro.RegraDoProduto;
import br.edu.uninassau.vivamais.payload.ContatoPayload.Acionamento;
import br.edu.uninassau.vivamais.payload.ContatoPayload.Contato;
import br.edu.uninassau.vivamais.payload.ContatoPayload.NovoContato;
import br.edu.uninassau.vivamais.payload.ContatoPayload.PedidoAcionamento;
import br.edu.uninassau.vivamais.repositorio.AcionamentoRepositorio;
import br.edu.uninassau.vivamais.repositorio.ContatoRepositorio;
import br.edu.uninassau.vivamais.repositorio.TrajetoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Rede de confiança e botão de emergência.
 *
 * A regra de produto que mais importa aqui: acionar a emergência não pode
 * depender de o titular escolher alguém. Sem contato informado, vai o
 * primeiro da ordem — e, se não houver nenhum cadastrado, o erro diz
 * exatamente o que fazer.
 */
@Service
public class ServicoEmergencia {

    private final ContatoRepositorio contatos;
    private final AcionamentoRepositorio acionamentos;
    private final TrajetoRepositorio trajetos;

    public ServicoEmergencia(ContatoRepositorio contatos, AcionamentoRepositorio acionamentos,
                             TrajetoRepositorio trajetos) {
        this.contatos = contatos;
        this.acionamentos = acionamentos;
        this.trajetos = trajetos;
    }

    @Transactional(readOnly = true)
    public List<Contato> listar(UUID conta) {
        return contatos.findByContaIdOrderByOrdem(conta).stream().map(Contato::de).toList();
    }

    /** Só quem recebe emergência, na ordem em que será chamado. */
    @Transactional(readOnly = true)
    public List<Contato> paraEmergencia(UUID conta) {
        return contatos.findByContaIdAndRecebeEmergenciaTrueOrderByOrdem(conta)
                .stream().map(Contato::de).toList();
    }

    @Transactional
    public Contato cadastrar(UUID conta, NovoContato pedido) {
        ContatoConfianca c = new ContatoConfianca(conta, pedido.nome().trim(), pedido.telefone(),
                pedido.parentesco(), pedido.ordem(), pedido.recebeEmergencia(),
                pedido.acompanhaTrajeto());
        return Contato.de(contatos.save(c));
    }

    @Transactional
    public void remover(UUID contatoId) {
        ContatoConfianca c = contatos.findById(contatoId)
                .orElseThrow(() -> new RecursoInexistente("Contato", contatoId));
        contatos.delete(c);
    }

    /**
     * Registra o acionamento. O envio da ligação ou da mensagem é feito pelo
     * aparelho; aqui fica o registro do episódio, que é o que a família e o
     * histórico precisam.
     */
    @Transactional
    public Acionamento acionar(UUID conta, PedidoAcionamento pedido) {
        ContatoConfianca alvo = escolherContato(conta, pedido.contatoId());

        UUID trajetoEmCurso = trajetos
                .findByContaIdAndSituacao(conta, SituacaoTrajeto.EM_ANDAMENTO)
                .map(Trajeto::getId)
                .orElse(null);

        AcionamentoEmergencia a = acionamentos.save(new AcionamentoEmergencia(
                conta, alvo.getId(), trajetoEmCurso, pedido.tipo(), pedido.observacao()));

        return Acionamento.de(a, alvo);
    }

    @Transactional(readOnly = true)
    public List<Acionamento> historico(UUID conta) {
        return acionamentos.findTop20ByContaIdOrderByAcionadoEmDesc(conta).stream()
                .map(a -> Acionamento.de(a, a.getContatoId() == null ? null
                        : contatos.findById(a.getContatoId()).orElse(null)))
                .toList();
    }

    private ContatoConfianca escolherContato(UUID conta, UUID informado) {
        if (informado != null) {
            return contatos.findById(informado)
                    .orElseThrow(() -> new RecursoInexistente("Contato", informado));
        }
        return contatos.findByContaIdAndRecebeEmergenciaTrueOrderByOrdem(conta).stream()
                .findFirst()
                .orElseThrow(() -> new RegraDoProduto(
                        "Nenhum contato de emergência cadastrado. "
                      + "Cadastre pelo menos uma pessoa de confiança em Meu perfil."));
    }
}
