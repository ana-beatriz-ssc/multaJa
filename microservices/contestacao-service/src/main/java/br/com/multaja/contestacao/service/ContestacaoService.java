package br.com.multaja.contestacao.service;

import br.com.multaja.api.PrazoContestacao;
import br.com.multaja.api.dto.NotificacaoDTO;
import br.com.multaja.api.enums.DecisaoContestacao;
import br.com.multaja.api.enums.Perfil;
import br.com.multaja.api.enums.StatusContestacao;
import br.com.multaja.api.enums.StatusNotificacao;
import br.com.multaja.contestacao.client.NotificacaoIntegracao;
import br.com.multaja.contestacao.dto.ContestacaoDTO;
import br.com.multaja.contestacao.dto.NovaContestacaoDTO;
import br.com.multaja.contestacao.dto.RespostaContestacaoDTO;
import br.com.multaja.contestacao.entity.Contestacao;
import br.com.multaja.contestacao.repository.ContestacaoRepository;
import br.com.multaja.util.excecao.AcessoNegadoException;
import br.com.multaja.util.excecao.ConflitoException;
import br.com.multaja.util.excecao.RecursoNaoEncontradoException;
import br.com.multaja.util.excecao.RegraNegocioException;
import br.com.multaja.util.excecao.RequisicaoInvalidaException;
import br.com.multaja.util.seguranca.UsuarioAutenticado;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class ContestacaoService {

    private static final Logger log = LoggerFactory.getLogger(ContestacaoService.class);
    private static final DateTimeFormatter FORMATO_PRAZO = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final ContestacaoRepository contestacaoRepository;
    private final NotificacaoIntegracao notificacaoIntegracao;
    private final Clock relogio;

    public ContestacaoService(ContestacaoRepository contestacaoRepository,
                              NotificacaoIntegracao notificacaoIntegracao, Clock relogio) {
        this.contestacaoRepository = contestacaoRepository;
        this.notificacaoIntegracao = notificacaoIntegracao;
        this.relogio = relogio;
    }

    public ContestacaoDTO criar(UsuarioAutenticado usuario, NovaContestacaoDTO dados) {
        usuario.exigirPerfil(Perfil.PROPRIETARIO);
        NotificacaoDTO notificacao = notificacaoIntegracao.buscar(dados.notificacaoId());

        if (!usuario.possuiUnidade(notificacao.unidadeId())) {
            throw new AcessoNegadoException("Você só pode contestar notificações das suas unidades.");
        }
        if (contestacaoRepository.existsByNotificacaoId(notificacao.id())) {
            throw new ConflitoException("Esta notificação já possui uma contestação.");
        }
        if (notificacao.status() != StatusNotificacao.PENDENTE) {
            throw new RegraNegocioException("Só é possível contestar notificações com status Pendente. Status atual: "
                    + notificacao.status().getRotulo() + ".");
        }
        OffsetDateTime agora = OffsetDateTime.now(relogio);
        if (PrazoContestacao.expirado(notificacao.dataRegistro(), agora)) {
            String prazo = PrazoContestacao.prazoFinal(notificacao.dataRegistro())
                    .atZoneSameInstant(PrazoContestacao.FUSO).format(FORMATO_PRAZO);
            throw new RegraNegocioException("O prazo para contestar esta notificação expirou em " + prazo + ".");
        }

        Contestacao contestacao = contestacaoRepository.saveAndFlush(new Contestacao(
                notificacao.id(), usuario.id(), dados.texto().trim(), agora, StatusContestacao.AGUARDANDO_ANALISE));
        try {
            notificacaoIntegracao.alterarStatus(notificacao.id(), StatusNotificacao.CONTESTADA);
        } catch (RuntimeException erro) {
            contestacaoRepository.delete(contestacao);
            log.warn("Contestação da notificação {} desfeita: não foi possível atualizar o status da notificação.",
                    notificacao.id());
            throw erro;
        }
        log.info("Contestação registrada para a notificação {}.", notificacao.id());
        return paraDTO(contestacao);
    }

    public ContestacaoDTO buscarPorNotificacao(UsuarioAutenticado usuario, Long notificacaoId) {
        Contestacao contestacao = contestacaoRepository.findByNotificacaoId(notificacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Não há contestação para esta notificação."));
        if (!usuario.admin() && !contestacao.getProprietarioId().equals(usuario.id())) {
            throw new AcessoNegadoException("Você não tem permissão para acessar esta contestação.");
        }
        return paraDTO(contestacao);
    }

    @Transactional
    public ContestacaoDTO responder(UsuarioAutenticado usuario, Long id, RespostaContestacaoDTO resposta) {
        usuario.exigirPerfil(Perfil.ADMIN);
        Contestacao contestacao = contestacaoRepository.findByIdParaAtualizacao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Contestação não encontrada."));
        if (contestacao.getStatus() != StatusContestacao.AGUARDANDO_ANALISE) {
            throw new ConflitoException("Esta contestação já foi analisada e não pode ser respondida novamente.");
        }
        String justificativa = resposta.justificativa() == null ? "" : resposta.justificativa().trim();
        if (resposta.decisao() == DecisaoContestacao.REJEITAR && justificativa.isEmpty()) {
            throw new RequisicaoInvalidaException("A justificativa é obrigatória para rejeitar a contestação.");
        }
        StatusContestacao novoStatus = resposta.decisao() == DecisaoContestacao.ACEITAR
                ? StatusContestacao.ACEITA
                : StatusContestacao.REJEITADA;
        contestacao.responder(novoStatus, justificativa.isEmpty() ? null : justificativa, OffsetDateTime.now(relogio));
        contestacaoRepository.save(contestacao);
        notificacaoIntegracao.alterarStatus(contestacao.getNotificacaoId(), StatusNotificacao.ENCERRADA);
        log.info("Contestação {} respondida com o resultado {}.", id, novoStatus.getRotulo());
        return paraDTO(contestacao);
    }

    private ContestacaoDTO paraDTO(Contestacao contestacao) {
        return new ContestacaoDTO(
                contestacao.getId(),
                contestacao.getNotificacaoId(),
                contestacao.getProprietarioId(),
                contestacao.getTexto(),
                contestacao.getDataEnvio(),
                contestacao.getStatus(),
                contestacao.getJustificativa(),
                contestacao.getDataResposta());
    }
}
