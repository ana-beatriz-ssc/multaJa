package br.com.multaja.gateway.filtro;

import br.com.multaja.api.CabecalhosInternos;
import br.com.multaja.api.CabecalhosUsuario;
import br.com.multaja.api.enums.Perfil;
import br.com.multaja.util.jwt.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class FiltroAutenticacaoTest {

    private static final String SEGREDO = "segredo-de-teste-com-mais-de-trinta-e-dois-caracteres";

    private final JwtUtil jwtUtil = new JwtUtil(SEGREDO, Duration.ofHours(1));
    private final FiltroAutenticacao filtro = new FiltroAutenticacao(jwtUtil, new ObjectMapper());

    @Test
    void requisicaoSemTokenRetorna401() {
        Resultado resultado = executar(MockServerHttpRequest.get("/api/notificacoes"));

        assertThat(resultado.status()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(resultado.repassada()).isNull();
    }

    @Test
    void tokenInvalidoRetorna401() {
        Resultado resultado = executar(MockServerHttpRequest.get("/api/notificacoes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer nao.e.um.jwt"));

        assertThat(resultado.status()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void tokenExpiradoRetorna401() {
        String expirado = new JwtUtil(SEGREDO, Duration.ofSeconds(-5)).gerar(2L, "Ana", Perfil.PROPRIETARIO, List.of(1L));

        Resultado resultado = executar(MockServerHttpRequest.get("/api/notificacoes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expirado));

        assertThat(resultado.status()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void loginEPublicoMasCabecalhosForjadosSaoRemovidos() {
        Resultado resultado = executar(MockServerHttpRequest.post("/api/auth/login")
                .header(CabecalhosUsuario.PERFIL, "ADMIN")
                .header(CabecalhosInternos.TOKEN, "tentativa"));

        HttpHeaders repassados = resultado.repassada().getRequest().getHeaders();
        assertThat(repassados.containsKey(CabecalhosUsuario.PERFIL)).isFalse();
        assertThat(repassados.containsKey(CabecalhosInternos.TOKEN)).isFalse();
    }

    @Test
    void tokenValidoDefineAIdentidadeAPartirDoJwtEIgnoraCabecalhosDoCliente() {
        String token = jwtUtil.gerar(2L, "Ana", Perfil.PROPRIETARIO, List.of(1L, 2L));

        Resultado resultado = executar(MockServerHttpRequest.get("/api/notificacoes")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .header(CabecalhosUsuario.ID, "1")
                .header(CabecalhosUsuario.PERFIL, "ADMIN")
                .header(CabecalhosInternos.TOKEN, "tentativa"));

        HttpHeaders repassados = resultado.repassada().getRequest().getHeaders();
        assertThat(repassados.get(CabecalhosUsuario.ID)).containsExactly("2");
        assertThat(repassados.get(CabecalhosUsuario.PERFIL)).containsExactly("PROPRIETARIO");
        assertThat(repassados.get(CabecalhosUsuario.UNIDADES)).containsExactly("1,2");
        assertThat(repassados.containsKey(CabecalhosInternos.TOKEN)).isFalse();
    }

    @Test
    void rotasInternasNaoSaoExpostasMesmoComToken() {
        String token = jwtUtil.gerar(1L, "Síndico", Perfil.ADMIN, List.of());

        Resultado alterarStatus = executar(MockServerHttpRequest.patch("/api/notificacoes/1/status")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
        Resultado unidade = executar(MockServerHttpRequest.get("/api/unidades/1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token));

        assertThat(alterarStatus.status()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(unidade.status()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(alterarStatus.repassada()).isNull();
    }

    private Resultado executar(MockServerHttpRequest.BaseBuilder<?> requisicao) {
        MockServerWebExchange exchange = MockServerWebExchange.from(requisicao);
        AtomicReference<ServerWebExchange> repassada = new AtomicReference<>();
        GatewayFilterChain cadeia = trocado -> {
            repassada.set(trocado);
            return Mono.empty();
        };
        filtro.filter(exchange, cadeia).block();
        return new Resultado(exchange.getResponse().getStatusCode(), repassada.get());
    }

    private record Resultado(org.springframework.http.HttpStatusCode status, ServerWebExchange repassada) {
    }
}
