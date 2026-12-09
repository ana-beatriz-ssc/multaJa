package br.com.multaja.gateway.filtro;

import br.com.multaja.api.CabecalhosInternos;
import br.com.multaja.api.CabecalhosUsuario;
import br.com.multaja.util.jwt.DadosToken;
import br.com.multaja.util.jwt.JwtUtil;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.ExpiredJwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class FiltroAutenticacao implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(FiltroAutenticacao.class);

    private static final String ROTA_LOGIN = "/api/auth/login";
    private static final String PREFIXO_BEARER = "Bearer ";
    private static final List<Pattern> ROTAS_INTERNAS = List.of(
            Pattern.compile("^/api/notificacoes/[^/]+/status/?$"),
            Pattern.compile("^/api/unidades/.+$"));

    private final JwtUtil jwtUtil;
    private final ObjectMapper objectMapper;

    public FiltroAutenticacao(JwtUtil jwtUtil, ObjectMapper objectMapper) {
        this.jwtUtil = jwtUtil;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest requisicao = exchange.getRequest();
        String caminho = requisicao.getPath().value();

        if (ROTAS_INTERNAS.stream().anyMatch(padrao -> padrao.matcher(caminho).matches())) {
            return responderErro(exchange, HttpStatus.NOT_FOUND, "Recurso não encontrado.");
        }

        if (ROTA_LOGIN.equals(caminho)) {
            ServerHttpRequest limpa = requisicao.mutate().headers(this::removerCabecalhosUsuario).build();
            return chain.filter(exchange.mutate().request(limpa).build());
        }

        String autorizacao = requisicao.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (autorizacao == null || !autorizacao.startsWith(PREFIXO_BEARER)) {
            return responderErro(exchange, HttpStatus.UNAUTHORIZED, "Token de acesso ausente. Faça login para continuar.");
        }

        DadosToken dados;
        try {
            dados = jwtUtil.validar(autorizacao.substring(PREFIXO_BEARER.length()).trim());
        } catch (ExpiredJwtException e) {
            return responderErro(exchange, HttpStatus.UNAUTHORIZED, "Sessão expirada. Faça login novamente.");
        } catch (RuntimeException e) {
            log.debug("Token rejeitado: {}", e.getMessage());
            return responderErro(exchange, HttpStatus.UNAUTHORIZED, "Token de acesso inválido.");
        }

        String unidades = dados.unidades().stream().map(String::valueOf).collect(Collectors.joining(","));
        ServerHttpRequest autenticada = requisicao.mutate().headers(cabecalhos -> {
            removerCabecalhosUsuario(cabecalhos);
            cabecalhos.set(CabecalhosUsuario.ID, String.valueOf(dados.id()));
            cabecalhos.set(CabecalhosUsuario.PERFIL, dados.perfil().name());
            cabecalhos.set(CabecalhosUsuario.UNIDADES, unidades);
        }).build();
        return chain.filter(exchange.mutate().request(autenticada).build());
    }

    @Override
    public int getOrder() {
        return -100;
    }

    private void removerCabecalhosUsuario(HttpHeaders cabecalhos) {
        List<String> nomes = cabecalhos.keySet().stream()
                .filter(nome -> nome.regionMatches(true, 0, CabecalhosUsuario.PREFIXO, 0, CabecalhosUsuario.PREFIXO.length()))
                .toList();
        nomes.forEach(cabecalhos::remove);
        // o token interno so circula entre os microsservicos; um cliente nunca pode envia-lo
        cabecalhos.remove(CabecalhosInternos.TOKEN);
    }

    private Mono<Void> responderErro(ServerWebExchange exchange, HttpStatus status, String mensagem) {
        ServerHttpResponse resposta = exchange.getResponse();
        resposta.setStatusCode(status);
        resposta.getHeaders().setContentType(new MediaType(MediaType.APPLICATION_JSON, StandardCharsets.UTF_8));
        Map<String, Object> corpo = new LinkedHashMap<>();
        corpo.put("status", status.value());
        corpo.put("mensagem", mensagem);
        corpo.put("timestamp", OffsetDateTime.now().toString());
        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(corpo);
        } catch (JsonProcessingException e) {
            bytes = ("{\"status\":" + status.value() + "}").getBytes(StandardCharsets.UTF_8);
        }
        return resposta.writeWith(Mono.just(resposta.bufferFactory().wrap(bytes)));
    }
}
