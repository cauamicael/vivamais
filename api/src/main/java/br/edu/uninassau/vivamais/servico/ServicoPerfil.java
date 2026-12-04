package br.edu.uninassau.vivamais.servico;

import br.edu.uninassau.vivamais.dominio.Consentimento;
import br.edu.uninassau.vivamais.dominio.Conta;
import br.edu.uninassau.vivamais.dominio.PreferenciaAcessibilidade;
import br.edu.uninassau.vivamais.dominio.tipo.FinalidadeDado;
import br.edu.uninassau.vivamais.erro.RecursoInexistente;
import br.edu.uninassau.vivamais.payload.PerfilPayload.Acessibilidade;
import br.edu.uninassau.vivamais.payload.PerfilPayload.AjusteAcessibilidade;
import br.edu.uninassau.vivamais.payload.PerfilPayload.ConsentimentoItem;
import br.edu.uninassau.vivamais.payload.PerfilPayload.PedidoConsentimento;
import br.edu.uninassau.vivamais.payload.PerfilPayload.Perfil;
import br.edu.uninassau.vivamais.payload.ResumoPayload;
import br.edu.uninassau.vivamais.repositorio.ConsentimentoRepositorio;
import br.edu.uninassau.vivamais.repositorio.ConsultaRepositorio;
import br.edu.uninassau.vivamais.repositorio.ContaRepositorio;
import br.edu.uninassau.vivamais.repositorio.PreferenciaRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Meu perfil: quem é o titular, como ele quer ver o aplicativo e o que
 * autorizou.
 *
 * O consentimento é tratado como um ato, não como uma caixa de seleção:
 * conceder cria um registro com a versão do termo aceito, e revogar encerra
 * esse registro sem apagá-lo. Conceder de novo cria um novo registro — é
 * assim que fica possível responder "desde quando ele autorizou isto".
 */
@Service
public class ServicoPerfil {

    private final ContaRepositorio contas;
    private final PreferenciaRepositorio preferencias;
    private final ConsentimentoRepositorio consentimentos;
    private final ConsultaRepositorio consultas;

    public ServicoPerfil(ContaRepositorio contas, PreferenciaRepositorio preferencias,
                         ConsentimentoRepositorio consentimentos, ConsultaRepositorio consultas) {
        this.contas = contas;
        this.preferencias = preferencias;
        this.consentimentos = consentimentos;
        this.consultas = consultas;
    }

    @Transactional(readOnly = true)
    public Perfil ver(UUID contaId) {
        Conta conta = contas.findById(contaId)
                .orElseThrow(() -> new RecursoInexistente("Conta", contaId));

        PreferenciaAcessibilidade p = preferencias.findById(contaId).orElse(null);
        List<ConsentimentoItem> cs = consentimentos.findByContaIdOrderByConcedidoEmDesc(contaId)
                .stream().map(ConsentimentoItem::de).toList();

        return Perfil.de(conta, p, cs);
    }

    /** Ajusta fonte, contraste, voz, som e vibração. Cria o registro se faltar. */
    @Transactional
    public Acessibilidade ajustarAcessibilidade(UUID contaId, AjusteAcessibilidade pedido) {
        PreferenciaAcessibilidade p = preferencias.findById(contaId)
                .orElseGet(() -> new PreferenciaAcessibilidade(contaId));

        p.ajustar(pedido.escalaTexto(), pedido.altoContraste(), pedido.leituraEmVoz(),
                pedido.avisoSonoro(), pedido.avisoVibracao());

        return Acessibilidade.de(preferencias.save(p));
    }

    @Transactional
    public ConsentimentoItem conceder(UUID contaId, PedidoConsentimento pedido) {
        // Já vigente: devolve o que existe em vez de criar um segundo.
        return consentimentos
                .findByContaIdAndFinalidadeAndRevogadoEmIsNull(contaId, pedido.finalidade())
                .map(ConsentimentoItem::de)
                .orElseGet(() -> ConsentimentoItem.de(consentimentos.saveAndFlush(
                        new Consentimento(contaId, pedido.finalidade(), pedido.versaoTermo()))));
    }

    @Transactional
    public void revogar(UUID contaId, FinalidadeDado finalidade) {
        Consentimento c = consentimentos
                .findByContaIdAndFinalidadeAndRevogadoEmIsNull(contaId, finalidade)
                .orElseThrow(() -> new RecursoInexistente("Consentimento vigente", finalidade));
        c.revogar();
        consentimentos.save(c);
    }

    @Transactional(readOnly = true)
    public ResumoPayload resumoDaSemana(UUID contaId) {
        return consultas.resumoDaSemana(contaId)
                .map(ResumoPayload::de)
                .orElseThrow(() -> new RecursoInexistente("Conta", contaId));
    }
}
