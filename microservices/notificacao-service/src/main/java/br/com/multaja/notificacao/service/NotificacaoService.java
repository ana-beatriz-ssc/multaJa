package br.com.multaja.notificacao.service;

import br.com.multaja.api.PrazoContestacao;
import br.com.multaja.api.dto.NotificacaoDTO;
import br.com.multaja.api.dto.UnidadeDTO;
import br.com.multaja.api.enums.Perfil;
import br.com.multaja.api.enums.StatusNotificacao;
import br.com.multaja.notificacao.client.UnidadeIntegracao;
import br.com.multaja.notificacao.dto.NovaNotificacaoDTO;
import br.com.multaja.notificacao.entity.Notificacao;
import br.com.multaja.notificacao.repository.NotificacaoRepository;
import br.com.multaja.util.excecao.AcessoNegadoException;
import br.com.multaja.util.excecao.ConflitoException;
import br.com.multaja.util.excecao.RecursoNaoEncontradoException;
import br.com.multaja.util.seguranca.UsuarioAutenticado;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class NotificacaoService {

    private static final Logger log = LoggerFactory.getLogger(NotificacaoService.class);

    private final NotificacaoRepository notificacaoRepository;
    private final UnidadeIntegracao unidadeIntegracao;

    public NotificacaoService(NotificacaoRepository notificacaoRepository, UnidadeIntegracao unidadeIntegracao) {
        this.notificacaoRepository = notificacaoRepository;
        this.unidadeIntegracao = unidadeIntegracao;
    }

    public NotificacaoDTO registrar(UsuarioAutenticado usuario, NovaNotificacaoDTO dados) {
        usuario.exigirPerfil(Perfil.ADMIN);
        UnidadeDTO unidade = unidadeIntegracao.buscarUnidade(dados.unidadeId());
        Notificacao notificacao = new Notificacao(
                unidade.id(),
                unidade.identificacao(),
                unidade.proprietarioId(),
                dados.tipoInfracao(),
                dados.descricao().trim(),
                dados.dataOcorrencia(),
                OffsetDateTime.now(PrazoContestacao.FUSO),
                StatusNotificacao.PENDENTE);
        Notificacao salva = notificacaoRepository.save(notificacao);
        log.info("Notificação {} registrada para a unidade {}.", salva.getId(), salva.getUnidadeId());
        return paraDTO(salva);
    }

    public List<NotificacaoDTO> listar(UsuarioAutenticado usuario, Long unidadeId, StatusNotificacao status) {
        Specification<Notificacao> filtro = (raiz, consulta, cb) -> cb.conjunction();
        if (!usuario.admin()) {
            if (usuario.unidades().isEmpty()) {
                return List.of();
            }
            filtro = filtro.and((raiz, consulta, cb) -> raiz.get("unidadeId").in(usuario.unidades()));
        }
        if (unidadeId != null) {
            filtro = filtro.and((raiz, consulta, cb) -> cb.equal(raiz.get("unidadeId"), unidadeId));
        }
        if (status != null) {
            filtro = filtro.and((raiz, consulta, cb) -> cb.equal(raiz.get("status"), status));
        }
        return notificacaoRepository.findAll(filtro, Sort.by(Sort.Direction.DESC, "dataRegistro")).stream()
                .map(this::paraDTO)
                .toList();
    }

    public NotificacaoDTO buscar(UsuarioAutenticado usuario, Long id) {
        Notificacao notificacao = obter(id);
        if (!usuario.admin() && !usuario.possuiUnidade(notificacao.getUnidadeId())) {
            throw new AcessoNegadoException("Você não tem permissão para acessar esta notificação.");
        }
        return paraDTO(notificacao);
    }

    @Transactional
    public NotificacaoDTO editar(UsuarioAutenticado usuario, Long id, NovaNotificacaoDTO dados) {
        usuario.exigirPerfil(Perfil.ADMIN);
        Notificacao notificacao = obterParaAlteracao(id);
        exigirPendente(notificacao, "editadas");
        UnidadeDTO unidade = unidadeIntegracao.buscarUnidade(dados.unidadeId());
        notificacao.atualizarDados(
                unidade.id(),
                unidade.identificacao(),
                unidade.proprietarioId(),
                dados.tipoInfracao(),
                dados.descricao().trim(),
                dados.dataOcorrencia());
        Notificacao salva = notificacaoRepository.save(notificacao);
        log.info("Notificação {} editada.", id);
        return paraDTO(salva);
    }

    @Transactional
    public void excluir(UsuarioAutenticado usuario, Long id) {
        usuario.exigirPerfil(Perfil.ADMIN);
        Notificacao notificacao = obterParaAlteracao(id);
        exigirPendente(notificacao, "excluídas");
        notificacaoRepository.delete(notificacao);
        log.info("Notificação {} excluída.", id);
    }

    @Transactional
    public NotificacaoDTO alterarStatus(Long id, StatusNotificacao novoStatus) {
        Notificacao notificacao = obterParaAlteracao(id);
        StatusNotificacao atual = notificacao.getStatus();
        boolean permitido = (novoStatus == StatusNotificacao.CONTESTADA && atual == StatusNotificacao.PENDENTE)
                || (novoStatus == StatusNotificacao.ENCERRADA && atual == StatusNotificacao.CONTESTADA);
        if (!permitido) {
            throw new ConflitoException("Não é possível alterar o status da notificação de "
                    + atual.getRotulo() + " para " + novoStatus.getRotulo() + ".");
        }
        notificacao.setStatus(novoStatus);
        Notificacao salva = notificacaoRepository.save(notificacao);
        log.info("Status da notificação {} alterado de {} para {}.", id, atual.getRotulo(), novoStatus.getRotulo());
        return paraDTO(salva);
    }

    private Notificacao obter(Long id) {
        return notificacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Notificação não encontrada."));
    }

    private Notificacao obterParaAlteracao(Long id) {
        return notificacaoRepository.buscarParaAlteracao(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Notificação não encontrada."));
    }

    // depois de contestada, a notificacao precisa ficar como o proprietario a viu
    private void exigirPendente(Notificacao notificacao, String acao) {
        if (notificacao.getStatus() != StatusNotificacao.PENDENTE) {
            throw new ConflitoException("Só notificações com status Pendente podem ser " + acao
                    + ". Status atual: " + notificacao.getStatus().getRotulo() + ".");
        }
    }

    private NotificacaoDTO paraDTO(Notificacao notificacao) {
        return new NotificacaoDTO(
                notificacao.getId(),
                notificacao.getUnidadeId(),
                notificacao.getUnidadeIdentificacao(),
                notificacao.getProprietarioId(),
                notificacao.getTipoInfracao(),
                notificacao.getDescricao(),
                notificacao.getDataOcorrencia(),
                notificacao.getDataRegistro(),
                notificacao.getStatus(),
                notificacao.getStatus() == StatusNotificacao.CONTESTADA,
                PrazoContestacao.prazoFinal(notificacao.getDataRegistro()));
    }
}
