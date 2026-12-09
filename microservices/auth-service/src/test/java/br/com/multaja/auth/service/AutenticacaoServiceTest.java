package br.com.multaja.auth.service;

import br.com.multaja.api.enums.Perfil;
import br.com.multaja.auth.dto.LoginRequisicao;
import br.com.multaja.auth.dto.LoginResposta;
import br.com.multaja.auth.entity.Unidade;
import br.com.multaja.auth.entity.Usuario;
import br.com.multaja.auth.repository.UnidadeRepository;
import br.com.multaja.auth.repository.UsuarioRepository;
import br.com.multaja.util.excecao.NaoAutenticadoException;
import br.com.multaja.util.jwt.DadosToken;
import br.com.multaja.util.jwt.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutenticacaoServiceTest {

    private static final PasswordEncoder CODIFICADOR = new BCryptPasswordEncoder(4);

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private UnidadeRepository unidadeRepository;

    private final JwtUtil jwtUtil = new JwtUtil("segredo-de-teste-com-mais-de-trinta-e-dois-caracteres", Duration.ofHours(1));

    private AutenticacaoService service;

    @BeforeEach
    void configurar() {
        service = new AutenticacaoService(usuarioRepository, unidadeRepository, CODIFICADOR, jwtUtil);
    }

    @Test
    void loginDoProprietarioGeraTokenComSuasUnidades() {
        Usuario ana = usuario(2L, "Ana", "ana@multaja.com", "Prop@123", Perfil.PROPRIETARIO);
        when(usuarioRepository.findByEmailIgnoreCase("ana@multaja.com")).thenReturn(Optional.of(ana));
        when(unidadeRepository.findByProprietarioIdOrderByIdAsc(2L))
                .thenReturn(List.of(unidade(1L, "A-101", 2L), unidade(2L, "A-102", 2L)));

        LoginResposta resposta = service.autenticar(new LoginRequisicao("  ana@multaja.com ", "Prop@123"));

        DadosToken dados = jwtUtil.validar(resposta.token());
        assertThat(dados.id()).isEqualTo(2L);
        assertThat(dados.perfil()).isEqualTo(Perfil.PROPRIETARIO);
        assertThat(dados.unidades()).containsExactly(1L, 2L);
        assertThat(resposta.usuario().email()).isEqualTo("ana@multaja.com");
    }

    @Test
    void loginDoAdministradorNaoConsultaUnidades() {
        Usuario admin = usuario(1L, "Síndico", "admin@multaja.com", "Admin@123", Perfil.ADMIN);
        when(usuarioRepository.findByEmailIgnoreCase("admin@multaja.com")).thenReturn(Optional.of(admin));

        LoginResposta resposta = service.autenticar(new LoginRequisicao("admin@multaja.com", "Admin@123"));

        assertThat(jwtUtil.validar(resposta.token()).perfil()).isEqualTo(Perfil.ADMIN);
        verify(unidadeRepository, never()).findByProprietarioIdOrderByIdAsc(anyLong());
    }

    @Test
    void senhaErradaRetorna401() {
        Usuario ana = usuario(2L, "Ana", "ana@multaja.com", "Prop@123", Perfil.PROPRIETARIO);
        when(usuarioRepository.findByEmailIgnoreCase("ana@multaja.com")).thenReturn(Optional.of(ana));

        assertThatThrownBy(() -> service.autenticar(new LoginRequisicao("ana@multaja.com", "errada")))
                .isInstanceOf(NaoAutenticadoException.class)
                .satisfies(erro -> assertThat(((NaoAutenticadoException) erro).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void emailInexistenteRetornaAMesmaMensagemDaSenhaErrada() {
        when(usuarioRepository.findByEmailIgnoreCase("ninguem@multaja.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.autenticar(new LoginRequisicao("ninguem@multaja.com", "Prop@123")))
                .isInstanceOf(NaoAutenticadoException.class)
                .hasMessage("E-mail ou senha inválidos.");
    }

    private Usuario usuario(Long id, String nome, String email, String senha, Perfil perfil) {
        Usuario usuario = new Usuario(nome, email, CODIFICADOR.encode(senha), perfil);
        ReflectionTestUtils.setField(usuario, "id", id);
        return usuario;
    }

    private Unidade unidade(Long id, String identificacao, Long proprietarioId) {
        Unidade unidade = new Unidade(identificacao, proprietarioId);
        ReflectionTestUtils.setField(unidade, "id", id);
        return unidade;
    }
}
