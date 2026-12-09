package br.com.multaja.contestacao.service;

import br.com.multaja.api.PrazoContestacao;
import br.com.multaja.api.dto.NotificacaoDTO;
import br.com.multaja.api.enums.DecisaoContestacao;
import br.com.multaja.api.enums.Perfil;
import br.com.multaja.api.enums.StatusContestacao;
import br.com.multaja.api.enums.StatusNotificacao;
import br.com.multaja.api.enums.TipoInfracao;
import br.com.multaja.contestacao.client.NotificacaoIntegracao;
import br.com.multaja.contestacao.dto.ContestacaoDTO;
import br.com.multaja.contestacao.dto.NovaContestacaoDTO;
import br.com.multaja.contestacao.dto.RespostaContestacaoDTO;
import br.com.multaja.contestacao.entity.Contestacao;
import br.com.multaja.contestacao.repository.ContestacaoRepository;
import br.com.multaja.util.excecao.AcessoNegadoException;
import br.com.multaja.util.excecao.ConflitoException;
import br.com.multaja.util.excecao.RegraNegocioException;
import br.com.multaja.util.excecao.RequisicaoInvalidaException;
import br.com.multaja.util.excecao.ServicoIndisponivelException;
import br.com.multaja.util.seguranca.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContestacaoServiceTest {

    private static final OffsetDateTime AGORA = OffsetDateTime.of(2026, 12, 10, 12, 0, 0, 0, ZoneOffset.ofHours(-3));
    private static final Long NOTIFICACAO_ID = 10L;

    @Mock
    private ContestacaoRepository contestacaoRepository;

    @Mock
    private NotificacaoIntegracao notificacaoIntegracao;

    private ContestacaoService service;

    private final UsuarioAutenticado proprietario = new UsuarioAutenticado(2L, Perfil.PROPRIETARIO, List.of(1L, 2L));
    private final UsuarioAutenticado admin = new UsuarioAutenticado(1L, Perfil.ADMIN, List.of());

    @BeforeEach
    void configurar() {
        Clock relogio = Clock.fixed(AGORA.toInstant(), PrazoContestacao.FUSO);
        service = new ContestacaoService(contestacaoRepository, notificacaoIntegracao, relogio);
    }

    @Test
    void devePermitirContestacaoDentroDoPrazoComStatusPendente() {
        when(notificacaoIntegracao.buscar(NOTIFICACAO_ID))
                .thenReturn(notificacao(1L, StatusNotificacao.PENDENTE, AGORA.minusDays(2)));
        when(contestacaoRepository.existsByNotificacaoId(NOTIFICACAO_ID)).thenReturn(false);
        when(contestacaoRepository.saveAndFlush(any(Contestacao.class))).thenAnswer(chamada -> chamada.getArgument(0));

        ContestacaoDTO resultado = service.criar(proprietario, new NovaContestacaoDTO(NOTIFICACAO_ID, "  Não houve barulho.  "));

        assertThat(resultado.status()).isEqualTo(StatusContestacao.AGUARDANDO_ANALISE);
        assertThat(resultado.texto()).isEqualTo("Não houve barulho.");
        assertThat(resultado.proprietarioId()).isEqualTo(2L);
        verify(notificacaoIntegracao).alterarStatus(NOTIFICACAO_ID, StatusNotificacao.CONTESTADA);
    }

    @Test
    void devePermitirContestacaoNoUltimoDiaDoPrazo() {
        OffsetDateTime registro = OffsetDateTime.of(2026, 12, 5, 9, 0, 0, 0, ZoneOffset.ofHours(-3));
        when(notificacaoIntegracao.buscar(NOTIFICACAO_ID))
                .thenReturn(notificacao(1L, StatusNotificacao.PENDENTE, registro));
        when(contestacaoRepository.existsByNotificacaoId(NOTIFICACAO_ID)).thenReturn(false);
        when(contestacaoRepository.saveAndFlush(any(Contestacao.class))).thenAnswer(chamada -> chamada.getArgument(0));

        ContestacaoDTO resultado = service.criar(proprietario, new NovaContestacaoDTO(NOTIFICACAO_ID, "Contestação."));

        assertThat(resultado.status()).isEqualTo(StatusContestacao.AGUARDANDO_ANALISE);
    }

    @Test
    void deveRecusarContestacaoQuandoStatusNaoForPendente() {
        when(notificacaoIntegracao.buscar(NOTIFICACAO_ID))
                .thenReturn(notificacao(1L, StatusNotificacao.ENCERRADA, AGORA.minusDays(1)));
        when(contestacaoRepository.existsByNotificacaoId(NOTIFICACAO_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.criar(proprietario, new NovaContestacaoDTO(NOTIFICACAO_ID, "Texto")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Pendente");
        verify(contestacaoRepository, never()).saveAndFlush(any());
    }

    @Test
    void deveRecusarContestacaoComPrazoExpirado() {
        when(notificacaoIntegracao.buscar(NOTIFICACAO_ID))
                .thenReturn(notificacao(1L, StatusNotificacao.PENDENTE, AGORA.minusDays(10)));
        when(contestacaoRepository.existsByNotificacaoId(NOTIFICACAO_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.criar(proprietario, new NovaContestacaoDTO(NOTIFICACAO_ID, "Texto")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("prazo");
        verify(contestacaoRepository, never()).saveAndFlush(any());
    }

    @Test
    void deveRecusarContestacaoDuplicada() {
        when(notificacaoIntegracao.buscar(NOTIFICACAO_ID))
                .thenReturn(notificacao(1L, StatusNotificacao.CONTESTADA, AGORA.minusDays(1)));
        when(contestacaoRepository.existsByNotificacaoId(NOTIFICACAO_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.criar(proprietario, new NovaContestacaoDTO(NOTIFICACAO_ID, "Texto")))
                .isInstanceOf(ConflitoException.class);
        verify(contestacaoRepository, never()).saveAndFlush(any());
    }

    @Test
    void deveRecusarContestacaoDeNotificacaoDeOutraUnidade() {
        when(notificacaoIntegracao.buscar(NOTIFICACAO_ID))
                .thenReturn(notificacao(3L, StatusNotificacao.PENDENTE, AGORA.minusDays(1)));

        assertThatThrownBy(() -> service.criar(proprietario, new NovaContestacaoDTO(NOTIFICACAO_ID, "Texto")))
                .isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void deveDesfazerContestacaoQuandoFalharAlteracaoDeStatus() {
        when(notificacaoIntegracao.buscar(NOTIFICACAO_ID))
                .thenReturn(notificacao(1L, StatusNotificacao.PENDENTE, AGORA.minusDays(1)));
        when(contestacaoRepository.existsByNotificacaoId(NOTIFICACAO_ID)).thenReturn(false);
        when(contestacaoRepository.saveAndFlush(any(Contestacao.class))).thenAnswer(chamada -> chamada.getArgument(0));
        when(notificacaoIntegracao.alterarStatus(NOTIFICACAO_ID, StatusNotificacao.CONTESTADA))
                .thenThrow(new ServicoIndisponivelException("Serviço temporariamente indisponível."));

        assertThatThrownBy(() -> service.criar(proprietario, new NovaContestacaoDTO(NOTIFICACAO_ID, "Texto")))
                .isInstanceOf(ServicoIndisponivelException.class);
        verify(contestacaoRepository).delete(any(Contestacao.class));
    }

    @Test
    void deveAceitarContestacaoEEncerrarNotificacao() {
        when(contestacaoRepository.findByIdParaAtualizacao(5L)).thenReturn(Optional.of(aguardandoAnalise()));

        ContestacaoDTO resultado = service.responder(admin, 5L, new RespostaContestacaoDTO(DecisaoContestacao.ACEITAR, null));

        assertThat(resultado.status()).isEqualTo(StatusContestacao.ACEITA);
        assertThat(resultado.dataResposta()).isNotNull();
        verify(notificacaoIntegracao).alterarStatus(NOTIFICACAO_ID, StatusNotificacao.ENCERRADA);
    }

    @Test
    void deveExigirJustificativaAoRejeitar() {
        when(contestacaoRepository.findByIdParaAtualizacao(5L)).thenReturn(Optional.of(aguardandoAnalise()));

        assertThatThrownBy(() -> service.responder(admin, 5L, new RespostaContestacaoDTO(DecisaoContestacao.REJEITAR, "   ")))
                .isInstanceOf(RequisicaoInvalidaException.class)
                .hasMessageContaining("justificativa");
        verify(notificacaoIntegracao, never()).alterarStatus(anyLong(), any());
    }

    @Test
    void deveRejeitarComJustificativaEEncerrarNotificacao() {
        when(contestacaoRepository.findByIdParaAtualizacao(5L)).thenReturn(Optional.of(aguardandoAnalise()));

        ContestacaoDTO resultado = service.responder(admin, 5L,
                new RespostaContestacaoDTO(DecisaoContestacao.REJEITAR, "Infração registrada em vídeo."));

        assertThat(resultado.status()).isEqualTo(StatusContestacao.REJEITADA);
        assertThat(resultado.justificativa()).isEqualTo("Infração registrada em vídeo.");
        verify(notificacaoIntegracao).alterarStatus(NOTIFICACAO_ID, StatusNotificacao.ENCERRADA);
    }

    @Test
    void deveRecusarRespostaDeContestacaoQueNaoEstaAguardandoAnalise() {
        Contestacao jaAnalisada = aguardandoAnalise();
        jaAnalisada.responder(StatusContestacao.ACEITA, null, AGORA);
        when(contestacaoRepository.findByIdParaAtualizacao(5L)).thenReturn(Optional.of(jaAnalisada));

        assertThatThrownBy(() -> service.responder(admin, 5L, new RespostaContestacaoDTO(DecisaoContestacao.ACEITAR, null)))
                .isInstanceOf(ConflitoException.class);
        verify(notificacaoIntegracao, never()).alterarStatus(anyLong(), any());
    }

    @Test
    void deveRecusarRespostaDeProprietario() {
        assertThatThrownBy(() -> service.responder(proprietario, 5L, new RespostaContestacaoDTO(DecisaoContestacao.ACEITAR, null)))
                .isInstanceOf(AcessoNegadoException.class);
    }

    private NotificacaoDTO notificacao(Long unidadeId, StatusNotificacao status, OffsetDateTime dataRegistro) {
        return new NotificacaoDTO(NOTIFICACAO_ID, unidadeId, "Bloco A — Apto 101", 2L, TipoInfracao.BARULHO,
                "Som alto.", LocalDate.of(2026, 12, 1), dataRegistro, status,
                status == StatusNotificacao.CONTESTADA, PrazoContestacao.prazoFinal(dataRegistro));
    }

    private Contestacao aguardandoAnalise() {
        return new Contestacao(NOTIFICACAO_ID, 2L, "Não houve barulho.", AGORA.minusDays(1),
                StatusContestacao.AGUARDANDO_ANALISE);
    }
}
