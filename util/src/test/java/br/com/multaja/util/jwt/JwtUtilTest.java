package br.com.multaja.util.jwt;

import br.com.multaja.api.enums.Perfil;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    private static final String SEGREDO = "segredo-de-teste-com-mais-de-trinta-e-dois-caracteres";

    private final JwtUtil jwtUtil = new JwtUtil(SEGREDO, Duration.ofHours(1));

    @Test
    void tokenGeradoDeveConterIdentidadePerfilEUnidades() {
        String token = jwtUtil.gerar(2L, "Ana", Perfil.PROPRIETARIO, List.of(1L, 2L));

        DadosToken dados = jwtUtil.validar(token);

        assertThat(dados.id()).isEqualTo(2L);
        assertThat(dados.nome()).isEqualTo("Ana");
        assertThat(dados.perfil()).isEqualTo(Perfil.PROPRIETARIO);
        assertThat(dados.unidades()).containsExactly(1L, 2L);
    }

    @Test
    void tokenDeAdministradorNaoTemUnidades() {
        DadosToken dados = jwtUtil.validar(jwtUtil.gerar(1L, "Síndico", Perfil.ADMIN, List.of()));

        assertThat(dados.perfil()).isEqualTo(Perfil.ADMIN);
        assertThat(dados.unidades()).isEmpty();
    }

    @Test
    void deveRejeitarTokenAssinadoComOutroSegredo() {
        JwtUtil outro = new JwtUtil("outro-segredo-tambem-com-mais-de-trinta-e-dois-caracteres", Duration.ofHours(1));
        String token = outro.gerar(1L, "Intruso", Perfil.ADMIN, List.of());

        assertThatThrownBy(() -> jwtUtil.validar(token)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void deveRejeitarTokenAdulterado() {
        String token = jwtUtil.gerar(2L, "Ana", Perfil.PROPRIETARIO, List.of(1L));
        String adulterado = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");

        assertThatThrownBy(() -> jwtUtil.validar(adulterado)).isInstanceOf(RuntimeException.class);
    }

    @Test
    void deveRejeitarTokenExpirado() {
        JwtUtil expirado = new JwtUtil(SEGREDO, Duration.ofSeconds(-5));
        String token = expirado.gerar(2L, "Ana", Perfil.PROPRIETARIO, List.of(1L));

        assertThatThrownBy(() -> jwtUtil.validar(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void naoDeveAceitarSegredoCurto() {
        assertThatThrownBy(() -> new JwtUtil("curto", Duration.ofHours(1)))
                .isInstanceOf(IllegalStateException.class);
    }
}
