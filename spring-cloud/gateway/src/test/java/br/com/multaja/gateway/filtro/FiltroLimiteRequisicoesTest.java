package br.com.multaja.gateway.filtro;

import br.com.multaja.gateway.limite.LimitadorRequisicoes;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class FiltroLimiteRequisicoesTest {

    private final LimitadorRequisicoes geral = new LimitadorRequisicoes(10, Duration.ofMinutes(1));
    private final LimitadorRequisicoes falhasLogin = new LimitadorRequisicoes(2, Duration.ofMinutes(1));
    private final FiltroLimiteRequisicoes filtro = new FiltroLimiteRequisicoes(geral, falhasLogin, new ObjectMapper());
    private final AtomicInteger repassadas = new AtomicInteger();

    @Test
    void excessoDeRequisicoesRetorna429ComRetryAfter() {
        for (int i = 0; i < 10; i++) {
            assertThat(executar(MockServerHttpRequest.get("/api/notificacoes"), HttpStatus.OK).getStatusCode())
                    .isEqualTo(HttpStatus.OK);
        }

        var resposta = executar(MockServerHttpRequest.get("/api/notificacoes"), HttpStatus.OK);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(resposta.getHeaders().getFirst(HttpHeaders.RETRY_AFTER)).isNotBlank();
        assertThat(repassadas.get()).isEqualTo(10);
    }

    @Test
    void loginsErradosEmExcessoSaoBloqueados() {
        executar(login(), HttpStatus.UNAUTHORIZED);
        executar(login(), HttpStatus.UNAUTHORIZED);

        var resposta = executar(login(), HttpStatus.OK);

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(repassadas.get()).isEqualTo(2);
    }

    @Test
    void loginsCertosNaoGastamOLimiteDeFalhas() {
        for (int i = 0; i < 5; i++) {
            assertThat(executar(login(), HttpStatus.OK).getStatusCode()).isEqualTo(HttpStatus.OK);
        }
        assertThat(repassadas.get()).isEqualTo(5);
    }

    @Test
    void usaOIpAcrescentadoPeloNginxNoXForwardedFor() {
        executar(login().header("X-Forwarded-For", "10.0.0.1"), HttpStatus.UNAUTHORIZED);
        executar(login().header("X-Forwarded-For", "10.0.0.1"), HttpStatus.UNAUTHORIZED);

        assertThat(executar(login().header("X-Forwarded-For", "10.0.0.1"), HttpStatus.OK).getStatusCode())
                .isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        // outro cliente atras do mesmo Nginx nao e afetado
        assertThat(executar(login().header("X-Forwarded-For", "10.0.0.2"), HttpStatus.OK).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    private MockServerHttpRequest.BaseBuilder<?> login() {
        return MockServerHttpRequest.post("/api/auth/login");
    }

    private org.springframework.http.server.reactive.ServerHttpResponse executar(
            MockServerHttpRequest.BaseBuilder<?> construtor, HttpStatus respostaDoServico) {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                construtor.remoteAddress(new InetSocketAddress("172.18.0.5", 40000)).build());
        GatewayFilterChain cadeia = troca -> {
            repassadas.incrementAndGet();
            troca.getResponse().setStatusCode(respostaDoServico);
            return Mono.empty();
        };
        filtro.filter(exchange, cadeia).block();
        return exchange.getResponse();
    }
}
