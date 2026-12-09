package br.com.multaja.notificacao.service;

import br.com.multaja.api.dto.NotificacaoDTO;
import br.com.multaja.api.dto.UnidadeDTO;
import br.com.multaja.api.enums.Perfil;
import br.com.multaja.api.enums.StatusNotificacao;
import br.com.multaja.api.enums.TipoInfracao;
import br.com.multaja.notificacao.client.UnidadeIntegracao;
import br.com.multaja.notificacao.dto.NovaNotificacaoDTO;
import br.com.multaja.notificacao.entity.Notificacao;
import br.com.multaja.notificacao.repository.NotificacaoRepository;
import br.com.multaja.util.excecao.AcessoNegadoException;
import br.com.multaja.util.excecao.ConflitoException;
import br.com.multaja.util.excecao.RecursoNaoEncontradoException;
import br.com.multaja.util.excecao.ServicoIndisponivelException;
import br.com.multaja.util.seguranca.UsuarioAutenticado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.time.OffsetDateTime;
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
class NotificacaoServiceTest {

    @Mock
    private NotificacaoRepository notificacaoRepository;

    @Mock
    private UnidadeIntegracao unidadeIntegracao;

    private NotificacaoService service;

    private final UsuarioAutenticado admin = new UsuarioAutenticado(1L, Perfil.ADMIN, List.of());
    private final UsuarioAutenticado ana = new UsuarioAutenticado(2L, Perfil.PROPRIETARIO, List.of(1L, 2L));
    private final UsuarioAutenticado bruno = new UsuarioAutenticado(3L, Perfil.PROPRIETARIO, List.of(3L));

    @BeforeEach
    void configurar() {
        service = new NotificacaoService(notificacaoRepository, unidadeIntegracao);
    }

    @Test
    void administradorRegistraNotificacaoPendenteAssociadaAoProprietarioDaUnidade() {
        when(unidadeIntegracao.buscarUnidade(1L)).thenReturn(new UnidadeDTO(1L, "Bloco A — Apto 101", 2L, "Ana"));
        when(notificacaoRepository.save(any(Notificacao.class))).thenAnswer(chamada -> comId(chamada.getArgument(0), 10L));

        NotificacaoDTO criada = service.registrar(admin,
                new NovaNotificacaoDTO(1L, TipoInfracao.BARULHO, "  Som alto após as 22h.  ", LocalDate.of(2026, 12, 1)));

        ArgumentCaptor<Notificacao> salva = ArgumentCaptor.forClass(Notificacao.class);
        verify(notificacaoRepository).save(salva.capture());
        assertThat(salva.getValue().getProprietarioId()).isEqualTo(2L);
        assertThat(salva.getValue().getUnidadeIdentificacao()).isEqualTo("Bloco A — Apto 101");
        assertThat(salva.getValue().getDescricao()).isEqualTo("Som alto após as 22h.");
        assertThat(criada.status()).isEqualTo(StatusNotificacao.PENDENTE);
        assertThat(criada.contestacaoAberta()).isFalse();
        assertThat(criada.prazoContestacao()).isAfter(criada.dataRegistro());
    }

    @Test
    void proprietarioNaoPodeRegistrarNotificacao() {
        assertThatThrownBy(() -> service.registrar(ana,
                new NovaNotificacaoDTO(1L, TipoInfracao.LIXO, "Lixo no corredor.", LocalDate.of(2026, 12, 1))))
                .isInstanceOf(AcessoNegadoException.class);
        verify(unidadeIntegracao, never()).buscarUnidade(anyLong());
        verify(notificacaoRepository, never()).save(any());
    }

    @Test
    void registroFalhaSemGravarQuandoOAuthServiceEstaIndisponivel() {
        when(unidadeIntegracao.buscarUnidade(1L)).thenThrow(new ServicoIndisponivelException("indisponível"));

        assertThatThrownBy(() -> service.registrar(admin,
                new NovaNotificacaoDTO(1L, TipoInfracao.ANIMAIS, "Cachorro solto.", LocalDate.of(2026, 12, 1))))
                .isInstanceOf(ServicoIndisponivelException.class);
        verify(notificacaoRepository, never()).save(any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void listagemConsultaOBancoComFiltrosEOrdenacao() {
        when(notificacaoRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.of(notificacao(10L, 1L, StatusNotificacao.CONTESTADA)));

        List<NotificacaoDTO> lista = service.listar(admin, 1L, StatusNotificacao.CONTESTADA);

        assertThat(lista).hasSize(1);
        assertThat(lista.get(0).contestacaoAberta()).isTrue();
        ArgumentCaptor<Sort> ordenacao = ArgumentCaptor.forClass(Sort.class);
        verify(notificacaoRepository).findAll(any(Specification.class), ordenacao.capture());
        assertThat(ordenacao.getValue().getOrderFor("dataRegistro").isDescending()).isTrue();
    }

    @Test
    @SuppressWarnings("unchecked")
    void proprietarioSemUnidadesRecebeListaVaziaSemConsultarOBanco() {
        UsuarioAutenticado semUnidades = new UsuarioAutenticado(9L, Perfil.PROPRIETARIO, List.of());

        assertThat(service.listar(semUnidades, null, null)).isEmpty();
        verify(notificacaoRepository, never()).findAll(any(Specification.class), any(Sort.class));
    }

    @Test
    void proprietarioVeDetalheDeNotificacaoDaSuaUnidade() {
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(notificacao(10L, 2L, StatusNotificacao.PENDENTE)));

        assertThat(service.buscar(ana, 10L).unidadeId()).isEqualTo(2L);
    }

    @Test
    void proprietarioNaoVeNotificacaoDeOutraUnidade() {
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(notificacao(10L, 1L, StatusNotificacao.PENDENTE)));

        assertThatThrownBy(() -> service.buscar(bruno, 10L)).isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void administradorVeQualquerNotificacao() {
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(notificacao(10L, 3L, StatusNotificacao.PENDENTE)));

        assertThat(service.buscar(admin, 10L).id()).isEqualTo(10L);
    }

    @Test
    void notificacaoInexistenteRetorna404() {
        when(notificacaoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscar(admin, 99L)).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void pendentePassaParaContestadaEContestadaParaEncerrada() {
        Notificacao notificacao = notificacao(10L, 1L, StatusNotificacao.PENDENTE);
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(notificacao));
        when(notificacaoRepository.save(notificacao)).thenReturn(notificacao);

        assertThat(service.alterarStatus(10L, StatusNotificacao.CONTESTADA).status()).isEqualTo(StatusNotificacao.CONTESTADA);
        assertThat(service.alterarStatus(10L, StatusNotificacao.ENCERRADA).status()).isEqualTo(StatusNotificacao.ENCERRADA);
    }

    @Test
    void naoPermitePularDePendenteParaEncerrada() {
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(notificacao(10L, 1L, StatusNotificacao.PENDENTE)));

        assertThatThrownBy(() -> service.alterarStatus(10L, StatusNotificacao.ENCERRADA))
                .isInstanceOf(ConflitoException.class);
        verify(notificacaoRepository, never()).save(any());
    }

    @Test
    void naoPermiteReabrirNotificacaoEncerrada() {
        when(notificacaoRepository.findById(10L)).thenReturn(Optional.of(notificacao(10L, 1L, StatusNotificacao.ENCERRADA)));

        assertThatThrownBy(() -> service.alterarStatus(10L, StatusNotificacao.CONTESTADA))
                .isInstanceOf(ConflitoException.class);
    }

    private Notificacao notificacao(Long id, Long unidadeId, StatusNotificacao status) {
        Notificacao notificacao = new Notificacao(unidadeId, "Unidade " + unidadeId, 2L, TipoInfracao.BARULHO,
                "Descrição", LocalDate.of(2026, 12, 1), OffsetDateTime.now(), status);
        return comId(notificacao, id);
    }

    private Notificacao comId(Notificacao notificacao, Long id) {
        ReflectionTestUtils.setField(notificacao, "id", id);
        return notificacao;
    }
}
