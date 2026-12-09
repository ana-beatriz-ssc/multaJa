package br.com.multaja.gateway.filtro;

import br.com.multaja.gateway.limite.LimitadorRequisicoes;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.support.ipresolver.RemoteAddressResolver;
import org.springframework.cloud.gateway.support.ipresolver.XForwardedRemoteAddressResolver;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;

/**
 * Bloqueia o excesso de requisicoes por IP antes de qualquer outro filtro:
 * um limite geral para toda a API e um limite de tentativas de login erradas (forca bruta).
 */
@Component
public class FiltroLimiteRequisicoes implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(FiltroLimiteRequisicoes.class);

    private static final String ROTA_LOGIN = "/api/auth/login";
    private static final String IP_DESCONHECIDO = "desconhecido";

    // o Nginx acrescenta o IP real ao fim do X-Forwarded-For; so essa ultima entrada e confiavel
    private final RemoteAddressResolver resolvedorIp = XForwardedRemoteAddressResolver.maxTrustedIndex(1);

    private final LimitadorRequisicoes limiteGeral;
    private final LimitadorRequisicoes limiteFalhasLogin;
    private final ObjectMapper objectMapper;

    public FiltroLimiteRequisicoes(@Qualifier("limiteGeral") LimitadorRequisicoes limiteGeral,
                                   @Qualifier("limiteFalhasLogin") LimitadorRequisicoes limiteFalhasLogin,
                                   ObjectMapper objectMapper) {
        this.limiteGeral = limiteGeral;
        this.limiteFalhasLogin = limiteFalhasLogin;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String ip = ipDoCliente(exchange);

        if (!limiteGeral.tentarConsumir(ip)) {
            log.warn("Limite geral de requisições atingido pelo IP {}.", ip);
            return recusar(exchange, limiteGeral.segundosAteLiberar(ip),
                    "Muitas requisições em pouco tempo. Aguarde alguns segundos e tente novamente.");
        }

        boolean login = HttpMethod.POST.equals(exchange.getRequest().getMethod())
                && ROTA_LOGIN.equals(exchange.getRequest().getPath().value());
        if (!login) {
            return chain.filter(exchange);
        }

        if (limiteFalhasLogin.esgotado(ip)) {
            long segundos = limiteFalhasLogin.segundosAteLiberar(ip);
            log.warn("Login bloqueado temporariamente para o IP {} por excesso de tentativas.", ip);
            return recusar(exchange, segundos,
                    "Muitas tentativas de login sem sucesso. Aguarde " + segundos + " segundos e tente novamente.");
        }
        // so as tentativas com senha errada (401) contam; logins certos nao gastam o limite
        return chain.filter(exchange).then(Mono.fromRunnable(() -> {
            if (HttpStatus.UNAUTHORIZED.equals(exchange.getResponse().getStatusCode())) {
                limiteFalhasLogin.registrar(ip);
            }
        }));
    }

    @Override
    public int getOrder() {
        // antes do FiltroAutenticacao (-100): requisicoes em excesso nem chegam a validar token
        return -200;
    }

    private String ipDoCliente(ServerWebExchange exchange) {
        InetSocketAddress endereco = resolvedorIp.resolve(exchange);
        return endereco == null ? IP_DESCONHECIDO : endereco.getHostString();
    }

    private Mono<Void> recusar(ServerWebExchange exchange, long segundos, String mensagem) {
        exchange.getResponse().getHeaders().set(HttpHeaders.RETRY_AFTER, String.valueOf(Math.max(segundos, 1)));
        return RespostaErro.escrever(exchange, objectMapper, HttpStatus.TOO_MANY_REQUESTS, mensagem);
    }
}
